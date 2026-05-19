package com.lin.coupon.service;

import cn.hutool.core.util.IdUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.coupon.config.CouponAsyncRabbitConfig;
import com.lin.coupon.domain.dto.internal.CouponSeckillClaimCommand;
import com.lin.coupon.domain.po.CouponTemplate;
import com.lin.coupon.domain.vo.CouponClaimRequestStatusVO;
import com.lin.coupon.domain.vo.CouponClaimSubmitVO;
import com.lin.coupon.enums.AsyncRequestStatus;
import com.lin.coupon.exception.CouponErrorCode;
import com.lin.coupon.mapper.UserCouponMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀领券异步协调器。
 * 负责 Redis 预扣、请求状态保存以及 RabbitMQ 投递。
 */
@Service
@RequiredArgsConstructor
public class CouponClaimAsyncService {

    private static final Duration REQUEST_TTL = Duration.ofHours(24);
    private static final String STOCK_KEY_PREFIX = "coupon:seckill:template:stock:";
    private static final String USER_COUNT_KEY_PREFIX = "coupon:seckill:template:user-count:";
    private static final String META_KEY_PREFIX = "coupon:seckill:template:meta:";
    private static final String REQUEST_KEY_PREFIX = "coupon:claim:request:";

    /**
     * 原子校验秒杀库存和用户限领次数。
     */
    private static final DefaultRedisScript<Long> CLAIM_SCRIPT = new DefaultRedisScript<>(
            """
                    local stock = tonumber(redis.call('get', KEYS[1]) or '-999999')
                    if stock == -999999 then
                        return 3
                    end
                    local current = tonumber(redis.call('hget', KEYS[2], ARGV[1]) or '0')
                    local limit = tonumber(ARGV[2] or '1')
                    if limit > 0 and current >= limit then
                        return 2
                    end
                    if stock >= 0 then
                        if stock <= 0 then
                            return 1
                        end
                        redis.call('decr', KEYS[1])
                    end
                    redis.call('hincrby', KEYS[2], ARGV[1], 1)
                    return 0
                    """,
            Long.class
    );

    /**
     * 消费失败时把 Redis 中的预扣库存和限领计数补回去。
     */
    private static final DefaultRedisScript<Long> COMPENSATE_SCRIPT = new DefaultRedisScript<>(
            """
                    local current = tonumber(redis.call('hget', KEYS[2], ARGV[1]) or '0')
                    if current > 1 then
                        redis.call('hincrby', KEYS[2], ARGV[1], -1)
                    elseif current == 1 then
                        redis.call('hdel', KEYS[2], ARGV[1])
                    end
                    local stock = tonumber(redis.call('get', KEYS[1]) or '-999999')
                    if stock >= 0 then
                        redis.call('incr', KEYS[1])
                    end
                    return 1
                    """,
            Long.class
    );

    private final StringRedisTemplate stringRedisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final UserCouponMapper userCouponMapper;

    /**
     * 预热秒杀模板的库存和元数据，避免首个请求再回源数据库。
     */
    public void preheatTemplate(CouponTemplate template) {
        if (template == null || template.getId() == null) {
            return;
        }
        int remainingStock = template.getTotalStock() == null || template.getTotalStock() == -1
                ? -1
                : Math.max((template.getTotalStock() == null ? 0 : template.getTotalStock())
                - (template.getIssuedStock() == null ? 0 : template.getIssuedStock()), 0);
        stringRedisTemplate.opsForValue().set(stockKey(template.getId()), String.valueOf(remainingStock));
        stringRedisTemplate.opsForHash().put(metaKey(template.getId()), "receiveLimit",
                String.valueOf(template.getReceiveLimitPerUser() == null ? 1 : template.getReceiveLimitPerUser()));
        stringRedisTemplate.opsForHash().put(metaKey(template.getId()), "totalStock",
                String.valueOf(template.getTotalStock() == null ? -1 : template.getTotalStock()));
        expireTemplateKeys(template.getId());
    }

    /**
     * 模板暂停后清理秒杀缓存，避免继续进入预扣流程。
     */
    public void clearTemplateCache(Long templateId) {
        if (templateId == null) {
            return;
        }
        stringRedisTemplate.delete(List.of(stockKey(templateId), userCountKey(templateId), metaKey(templateId)));
    }

    /**
     * 受理秒杀领券请求。
     * 这里只做 Redis 校验和消息投递，不直接写业务表。
     */
    public CouponClaimSubmitVO acceptClaim(Long userId, CouponTemplate template) {
        ensureUserCountInitialized(userId, template);

        Long result = stringRedisTemplate.execute(
                CLAIM_SCRIPT,
                List.of(stockKey(template.getId()), userCountKey(template.getId())),
                String.valueOf(userId),
                String.valueOf(template.getReceiveLimitPerUser() == null ? 1 : template.getReceiveLimitPerUser())
        );
        if (result == null || result == 3L) {
            throw CouponErrorCode.TEMPLATE_STATUS_CONFLICT.toException("秒杀优惠券缓存未就绪，请稍后重试");
        }
        if (result == 1L) {
            throw CouponErrorCode.OUT_OF_STOCK.toException();
        }
        if (result == 2L) {
            throw CouponErrorCode.RECEIVE_LIMIT_REACHED.toException();
        }

        String requestId = IdUtil.fastSimpleUUID();
        CouponClaimRequestStatusVO requestStatus = CouponClaimRequestStatusVO.builder()
                .requestId(requestId)
                .requestStatus(AsyncRequestStatus.PROCESSING.name())
                .message("请求已受理，正在排队领券")
                .build();
        saveRequestStatus(requestStatus);

        CouponSeckillClaimCommand command = new CouponSeckillClaimCommand();
        command.setRequestId(requestId);
        command.setUserId(userId);
        command.setTemplateId(template.getId());
        rabbitTemplate.convertAndSend(CouponAsyncRabbitConfig.CLAIM_EXCHANGE,
                CouponAsyncRabbitConfig.CLAIM_ROUTING_KEY, writeAsJson(command));

        return CouponClaimSubmitVO.builder()
                .accepted(true)
                .requestId(requestId)
                .requestStatus(AsyncRequestStatus.PROCESSING.name())
                .message("秒杀领券请求已受理，请稍后查询结果")
                .build();
    }

    public CouponClaimRequestStatusVO getRequestStatus(String requestId) {
        String raw = stringRedisTemplate.opsForValue().get(requestKey(requestId));
        if (raw == null || raw.isBlank()) {
            throw CouponErrorCode.CLAIM_REQUEST_NOT_FOUND.toException();
        }
        try {
            return objectMapper.readValue(raw, CouponClaimRequestStatusVO.class);
        } catch (JsonProcessingException exception) {
            throw CouponErrorCode.SAVE_FAILED.toException("领券请求状态解析失败");
        }
    }

    /**
     * 处理成功后回填轮询结果。
     */
    public void markSuccess(String requestId, Long userCouponId) {
        saveRequestStatus(CouponClaimRequestStatusVO.builder()
                .requestId(requestId)
                .requestStatus(AsyncRequestStatus.SUCCESS.name())
                .message("优惠券领取成功")
                .userCouponId(userCouponId)
                .build());
    }

    /**
     * 处理失败后回填轮询结果，并回补 Redis 预扣数据。
     */
    public void markFailed(String requestId, Long templateId, Long userId, String message) {
        if (templateId != null && userId != null) {
            stringRedisTemplate.execute(COMPENSATE_SCRIPT,
                    List.of(stockKey(templateId), userCountKey(templateId)), String.valueOf(userId));
        }
        saveRequestStatus(CouponClaimRequestStatusVO.builder()
                .requestId(requestId)
                .requestStatus(AsyncRequestStatus.FAILED.name())
                .message(message)
                .build());
    }

    private void ensureUserCountInitialized(Long userId, CouponTemplate template) {
        Integer receivedCount = userCouponMapper.countReceivedByUser(userId, template.getId());
        stringRedisTemplate.opsForHash().putIfAbsent(userCountKey(template.getId()),
                String.valueOf(userId), String.valueOf(receivedCount == null ? 0 : receivedCount));
        if (Boolean.FALSE.equals(stringRedisTemplate.hasKey(stockKey(template.getId())))) {
            preheatTemplate(template);
        }
    }

    private void expireTemplateKeys(Long templateId) {
        long seconds = REQUEST_TTL.getSeconds();
        stringRedisTemplate.expire(stockKey(templateId), seconds, TimeUnit.SECONDS);
        stringRedisTemplate.expire(userCountKey(templateId), seconds, TimeUnit.SECONDS);
        stringRedisTemplate.expire(metaKey(templateId), seconds, TimeUnit.SECONDS);
    }

    private void saveRequestStatus(CouponClaimRequestStatusVO status) {
        stringRedisTemplate.opsForValue().set(requestKey(status.getRequestId()), writeAsJson(status),
                REQUEST_TTL);
    }

    private String writeAsJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw CouponErrorCode.SAVE_FAILED.toException("异步消息序列化失败");
        }
    }

    private String stockKey(Long templateId) {
        return STOCK_KEY_PREFIX + templateId;
    }

    private String userCountKey(Long templateId) {
        return USER_COUNT_KEY_PREFIX + templateId;
    }

    private String metaKey(Long templateId) {
        return META_KEY_PREFIX + templateId;
    }

    private String requestKey(String requestId) {
        return REQUEST_KEY_PREFIX + requestId;
    }
}
