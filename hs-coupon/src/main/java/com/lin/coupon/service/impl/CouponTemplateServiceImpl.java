package com.lin.coupon.service.impl;

import com.lin.coupon.client.dto.UserCurrentInfoDTO;
import com.lin.coupon.domain.dto.CouponTemplateCreateDTO;
import com.lin.coupon.domain.dto.CouponTemplateQueryDTO;
import com.lin.coupon.domain.vo.AvailableCouponTemplateVO;
import com.lin.coupon.domain.vo.CouponTemplateListItemVO;
import com.lin.coupon.domain.po.CouponTemplate;
import com.lin.coupon.enums.CouponIssueMode;
import com.lin.coupon.enums.CouponTemplateStatus;
import com.lin.coupon.enums.CouponType;
import com.lin.coupon.enums.CouponValidType;
import com.lin.coupon.exception.CouponErrorCode;
import com.lin.coupon.mapper.CouponTemplateMapper;
import com.lin.coupon.mapper.UserCouponMapper;
import com.lin.coupon.response.PageResult;
import com.lin.coupon.service.CouponClaimAsyncService;
import com.lin.coupon.service.CouponAuthService;
import com.lin.coupon.service.ICouponTemplateService;
import com.lin.coupon.service.MerchantCouponPolicyService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 优惠券模板服务实现类
 * 负责优惠券模板的创建、发布、暂停、查询及库存计算等核心业务逻辑
 * 支持平台管理员和商家两种角色的差异化操作
 */
@Service
@RequiredArgsConstructor
public class CouponTemplateServiceImpl extends ServiceImpl<CouponTemplateMapper, CouponTemplate> implements ICouponTemplateService {

    /** 未删除状态标识 */
    private static final Integer NOT_DELETED = 0;
    /** 已删除状态标识 */
    private static final Integer DELETED = 1;
    /** 平台级商家ID（用于标识平台统一发放的优惠券） */
    private static final Long PLATFORM_MERCHANT_ID = 0L;

    private final CouponAuthService authService;
    private final UserCouponMapper userCouponMapper;
    private final CouponClaimAsyncService couponClaimAsyncService;
    private final MerchantCouponPolicyService merchantCouponPolicyService;

    /**
     * 管理员创建优惠券模板（可代商家创建或创建平台券）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTemplateByAdmin(CouponTemplateCreateDTO request) {
        UserCurrentInfoDTO admin = authService.requireCurrentAdmin();
        // 若未指定商家ID，则默认为平台券
        CouponTemplate template = buildTemplate(request, request.getMerchantId() == null ? PLATFORM_MERCHANT_ID : request.getMerchantId(),
                admin.getId());
        if (!save(template)) {
            throw CouponErrorCode.SAVE_FAILED.toException();
        }
        return template.getId();
    }

    /**
     * 商家创建自有优惠券模板
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTemplateByMerchant(CouponTemplateCreateDTO request) {
        Long merchantId = authService.requireCurrentMerchantId();
        Long operatorId = authService.requireCurrentUserId();
        validateMerchantIssueMode(request);
        CouponTemplate template = buildTemplate(request, merchantId, operatorId);
        if (!save(template)) {
            throw CouponErrorCode.SAVE_FAILED.toException();
        }
        return template.getId();
    }

    /**
     * 管理员分页查询优惠券模板（支持按商家和标题过滤）
     */
    @Override
    public PageResult<CouponTemplateListItemVO> queryAdminTemplates(CouponTemplateQueryDTO request) {
        authService.requireCurrentAdmin();
        Long merchantId = request == null ? null : request.getMerchantId();
        String titleKeyword = normalizeText(request == null ? null : request.getTitle());
        Integer status = request == null ? null : request.getStatus();
        Integer pageNum = request == null ? null : request.getPageNum();
        Integer pageSize = request == null ? null : request.getPageSize();
        List<CouponTemplateListItemVO> items = lambdaQuery()
                .eq(CouponTemplate::getDeleted, NOT_DELETED)
                .eq(merchantId != null, CouponTemplate::getMerchantId, merchantId)
                .like(StringUtils.hasText(titleKeyword), CouponTemplate::getTitle, titleKeyword)
                .orderByDesc(CouponTemplate::getCreatedAt)
                .list()
                .stream()
                .map(this::toTemplateListItemVO)
                .filter(item -> status == null || Objects.equals(item.getStatus(), status))
                .collect(Collectors.toList());
        return buildPageResult(items, pageNum, pageSize);
    }

    /**
     * 商家分页查询自有优惠券模板
     */
    @Override
    public PageResult<CouponTemplateListItemVO> queryMerchantTemplates(CouponTemplateQueryDTO request) {
        Long merchantId = authService.requireCurrentMerchantId();
        String titleKeyword = normalizeText(request == null ? null : request.getTitle());
        Integer status = request == null ? null : request.getStatus();
        Integer pageNum = request == null ? null : request.getPageNum();
        Integer pageSize = request == null ? null : request.getPageSize();
        List<CouponTemplateListItemVO> items = lambdaQuery()
                .eq(CouponTemplate::getDeleted, NOT_DELETED)
                .eq(CouponTemplate::getMerchantId, merchantId)
                .like(StringUtils.hasText(titleKeyword), CouponTemplate::getTitle, titleKeyword)
                .orderByDesc(CouponTemplate::getCreatedAt)
                .list()
                .stream()
                .map(this::toTemplateListItemVO)
                .filter(item -> status == null || Objects.equals(item.getStatus(), status))
                .collect(Collectors.toList());
        return buildPageResult(items, pageNum, pageSize);
    }

    /**
     * 管理员发布优惠券模板（将状态变更为进行中）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishTemplateByAdmin(Long templateId) {
        UserCurrentInfoDTO admin = authService.requireCurrentAdmin();
        CouponTemplate template = requireTemplate(templateId);
        publishTemplate(template, admin.getId());
    }

    /**
     * 管理员暂停优惠券模板（将状态变更为已暂停）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pauseTemplateByAdmin(Long templateId) {
        UserCurrentInfoDTO admin = authService.requireCurrentAdmin();
        CouponTemplate template = requireTemplate(templateId);
        pauseTemplate(template, admin.getId());
    }

    /**
     * 商家发布自有优惠券模板
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishTemplateByMerchant(Long templateId) {
        Long merchantId = authService.requireCurrentMerchantId();
        Long operatorId = authService.requireCurrentUserId();
        CouponTemplate template = requireMerchantTemplate(templateId, merchantId);
        if (parseIssueMode(template.getIssueMode()) == CouponIssueMode.SECKILL) {
            throw CouponErrorCode.TEMPLATE_STATUS_CONFLICT.toException("商户不能发布秒杀券，请由平台管理员统一发放");
        }
        publishTemplate(template, operatorId);
    }

    /**
     * 商家暂停自有优惠券模板
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pauseTemplateByMerchant(Long templateId) {
        Long merchantId = authService.requireCurrentMerchantId();
        Long operatorId = authService.requireCurrentUserId();
        CouponTemplate template = requireMerchantTemplate(templateId, merchantId);
        pauseTemplate(template, operatorId);
    }

    /**
     * 用户端查询可领取的优惠券模板
     * 包含平台券和指定商家券，过滤已过期、库存不足或已达领取上限的模板
     */
    @Override
    public List<AvailableCouponTemplateVO> queryAvailableTemplates(Long merchantId) {
        Long userId = authService.tryGetCurrentUserId();
        LocalDateTime now = LocalDateTime.now();
        boolean allowPlatformCoupons = merchantCouponPolicyService.allowPlatformCoupons(merchantId);
        return lambdaQuery()
                .eq(CouponTemplate::getDeleted, NOT_DELETED)
                .and(wrapper -> {
                    wrapper.eq(CouponTemplate::getMerchantId, merchantId);
                    if (allowPlatformCoupons && !Objects.equals(merchantId, PLATFORM_MERCHANT_ID)) {
                        wrapper.or().eq(CouponTemplate::getMerchantId, PLATFORM_MERCHANT_ID);
                    }
                })
                .orderByAsc(CouponTemplate::getIssueEndTime)
                .orderByDesc(CouponTemplate::getCreatedAt)
                .list()
                .stream()
                .filter(template -> resolveTemplateStatus(template, now) == CouponTemplateStatus.ACTIVE)
                .filter(this::hasStock)
                .map(template -> toAvailableTemplateVO(template, userId))
                .sorted(Comparator.comparing(AvailableCouponTemplateVO::getIssueEndTime,
                                Comparator.nullsLast(LocalDateTime::compareTo))
                        .thenComparing(AvailableCouponTemplateVO::getTemplateId))
                .collect(Collectors.toList());
    }

    /**
     * 构建优惠券模板实体并设置初始状态
     */
    private CouponTemplate buildTemplate(CouponTemplateCreateDTO request, Long merchantId, Long operatorId) {
        validateCreateRequest(request);
        LocalDateTime now = LocalDateTime.now();
        String title = normalizeText(request.getTitle());
        return new CouponTemplate()
                .setMerchantId(merchantId)
                .setTitle(title)
                .setCouponType(request.getCouponType())
                .setThresholdAmount(normalizeThreshold(request.getCouponType(), request.getThresholdAmount()))
                .setDiscountAmount(request.getDiscountAmount())
                .setDiscountRate(request.getDiscountRate())
                .setTotalStock(request.getTotalStock())
                .setIssuedStock(0)
                .setUsedStock(0)
                .setReceiveLimitPerUser(request.getReceiveLimitPerUser() == null ? 1 : request.getReceiveLimitPerUser())
                .setIssueMode(parseIssueMode(request.getIssueMode()).name())
                .setValidType(request.getValidType())
                .setStartTime(request.getStartTime())
                .setEndTime(request.getEndTime())
                .setValidDays(request.getValidDays())
                .setIssueStartTime(request.getIssueStartTime())
                .setIssueEndTime(request.getIssueEndTime())
                .setStatus(resolveInitialStatus(request.getIssueStartTime(), request.getIssueEndTime(), now).getCode())
                .setDeleted(NOT_DELETED)
                .setCreatedBy(operatorId)
                .setUpdatedBy(operatorId)
                .setCreatedAt(now)
                .setUpdatedAt(now);
    }

    /**
     * 秒杀券由平台统一管理，商家创建入口只允许普通券。
     */
    private void validateMerchantIssueMode(CouponTemplateCreateDTO request) {
        if (parseIssueMode(request == null ? null : request.getIssueMode()) == CouponIssueMode.SECKILL) {
            throw CouponErrorCode.TEMPLATE_INVALID.toException("商户暂不支持创建秒杀券，请联系平台管理员发放");
        }
    }

    /**
     * 校验创建请求参数的合法性（库存、时间区间、券类型参数匹配）
     */
    private void validateCreateRequest(CouponTemplateCreateDTO request) {
        if (request == null) {
            throw CouponErrorCode.TEMPLATE_INVALID.toException("创建参数不能为空");
        }
        String title = normalizeText(request.getTitle());
        if (!StringUtils.hasText(title)) {
            throw CouponErrorCode.TEMPLATE_INVALID.toException("优惠券标题不能为空");
        }
        if (request.getTotalStock() == null || request.getTotalStock() == 0 || request.getTotalStock() < -1) {
            throw CouponErrorCode.TEMPLATE_INVALID.toException("总库存必须为正整数或-1");
        }
        if (request.getReceiveLimitPerUser() != null && request.getReceiveLimitPerUser() < 1) {
            throw CouponErrorCode.TEMPLATE_INVALID.toException("每人限领数量至少为1");
        }
        if (request.getIssueStartTime() == null || request.getIssueEndTime() == null
                || !request.getIssueStartTime().isBefore(request.getIssueEndTime())) {
            throw CouponErrorCode.TEMPLATE_INVALID.toException("发券时间区间不合法");
        }

        CouponType couponType = parseCouponType(request.getCouponType());
        CouponValidType validType = parseValidType(request.getValidType());
        switch (couponType) {
            case FULL_REDUCTION -> {
                if (request.getThresholdAmount() == null || request.getDiscountAmount() == null || request.getDiscountRate() != null) {
                    throw CouponErrorCode.TEMPLATE_INVALID.toException("满减券参数不合法");
                }
            }
            case DISCOUNT -> {
                if (request.getDiscountRate() == null || request.getDiscountAmount() != null) {
                    throw CouponErrorCode.TEMPLATE_INVALID.toException("折扣券参数不合法");
                }
            }
            case CASH -> {
                if (request.getDiscountAmount() == null || request.getDiscountRate() != null) {
                    throw CouponErrorCode.TEMPLATE_INVALID.toException("代金券参数不合法");
                }
            }
        }

        switch (validType) {
            case FIXED_RANGE -> {
                if (request.getStartTime() == null || request.getEndTime() == null
                        || !request.getStartTime().isBefore(request.getEndTime())
                        || request.getValidDays() != null) {
                    throw CouponErrorCode.TEMPLATE_INVALID.toException("固定时间范围配置不合法");
                }
            }
            case RECEIVE_DAYS -> {
                if (request.getValidDays() == null || request.getValidDays() < 1
                        || request.getStartTime() != null || request.getEndTime() != null) {
                    throw CouponErrorCode.TEMPLATE_INVALID.toException("领取后有效天数配置不合法");
                }
            }
        }
    }

    /**
     * 发布模板：校验未结束后将状态变更为 ACTIVE
     */
    private void publishTemplate(CouponTemplate template, Long operatorId) {
        if (resolveTemplateStatus(template, LocalDateTime.now()) == CouponTemplateStatus.ENDED) {
            throw CouponErrorCode.TEMPLATE_STATUS_CONFLICT.toException("已结束的优惠券模板不能再发布");
        }
        LocalDateTime now = LocalDateTime.now();
        template.setStatus(CouponTemplateStatus.ACTIVE.getCode())
                .setUpdatedBy(operatorId)
                .setUpdatedAt(now);
        if (!updateById(template)) {
            throw CouponErrorCode.SAVE_FAILED.toException();
        }
        // 秒杀券发布后立即预热库存，避免首个请求回源数据库。
        if (parseIssueMode(template.getIssueMode()) == CouponIssueMode.SECKILL) {
            couponClaimAsyncService.preheatTemplate(template);
        } else {
            couponClaimAsyncService.clearTemplateCache(template.getId());
        }
    }

    /**
     * 暂停模板：校验未结束后将状态变更为 PAUSED
     */
    private void pauseTemplate(CouponTemplate template, Long operatorId) {
        if (resolveTemplateStatus(template, LocalDateTime.now()) == CouponTemplateStatus.ENDED) {
            throw CouponErrorCode.TEMPLATE_STATUS_CONFLICT.toException("已结束的优惠券模板不能暂停");
        }
        LocalDateTime now = LocalDateTime.now();
        template.setStatus(CouponTemplateStatus.PAUSED.getCode())
                .setUpdatedBy(operatorId)
                .setUpdatedAt(now);
        if (!updateById(template)) {
            throw CouponErrorCode.SAVE_FAILED.toException();
        }
        couponClaimAsyncService.clearTemplateCache(template.getId());
    }

    /**
     * 获取模板实体，校验未删除
     */
    private CouponTemplate requireTemplate(Long templateId) {
        CouponTemplate template = getById(templateId);
        if (template == null || Objects.equals(template.getDeleted(), DELETED)) {
            throw CouponErrorCode.TEMPLATE_NOT_FOUND.toException();
        }
        return template;
    }

    /**
     * 获取商家自有模板，越权访问时抛出异常
     */
    private CouponTemplate requireMerchantTemplate(Long templateId, Long merchantId) {
        CouponTemplate template = requireTemplate(templateId);
        if (!Objects.equals(template.getMerchantId(), merchantId)) {
            throw CouponErrorCode.TEMPLATE_FORBIDDEN.toException();
        }
        return template;
    }

    /**
     * 转换为管理员/商家后台列表展示对象
     */
    private CouponTemplateListItemVO toTemplateListItemVO(CouponTemplate template) {
        return CouponTemplateListItemVO.builder()
                .id(template.getId())
                .merchantId(template.getMerchantId())
                .title(template.getTitle())
                .couponType(template.getCouponType())
                .thresholdAmount(template.getThresholdAmount())
                .discountAmount(template.getDiscountAmount())
                .discountRate(template.getDiscountRate())
                .totalStock(template.getTotalStock())
                .issuedStock(template.getIssuedStock())
                .usedStock(template.getUsedStock())
                .remainingStock(calculateRemainingStock(template))
                .receiveLimitPerUser(template.getReceiveLimitPerUser())
                .issueMode(parseIssueMode(template.getIssueMode()).name())
                .validType(template.getValidType())
                .startTime(template.getStartTime())
                .endTime(template.getEndTime())
                .validDays(template.getValidDays())
                .issueStartTime(template.getIssueStartTime())
                .issueEndTime(template.getIssueEndTime())
                .status(resolveTemplateStatus(template, LocalDateTime.now()).getCode())
                .createdAt(template.getCreatedAt())
                .updatedAt(template.getUpdatedAt())
                .build();
    }

    /**
     * 转换为用户端可领取模板展示对象，包含已领取状态判断
     */
    private AvailableCouponTemplateVO toAvailableTemplateVO(CouponTemplate template, Long userId) {
        Integer receiveCount = userId == null ? null : userCouponMapper.countReceivedByUser(userId, template.getId());
        int limit = template.getReceiveLimitPerUser() == null ? 1 : template.getReceiveLimitPerUser();
        return AvailableCouponTemplateVO.builder()
                .templateId(template.getId())
                .merchantId(template.getMerchantId())
                .title(template.getTitle())
                .couponType(template.getCouponType())
                .thresholdAmount(template.getThresholdAmount())
                .discountAmount(template.getDiscountAmount())
                .discountRate(template.getDiscountRate())
                .totalStock(template.getTotalStock())
                .remainingStock(calculateRemainingStock(template))
                .receiveLimitPerUser(limit)
                .issueMode(parseIssueMode(template.getIssueMode()).name())
                .validType(template.getValidType())
                .startTime(template.getStartTime())
                .endTime(template.getEndTime())
                .validDays(template.getValidDays())
                .issueStartTime(template.getIssueStartTime())
                .issueEndTime(template.getIssueEndTime())
                .isClaimed(userId != null && receiveCount != null && receiveCount >= limit)
                .build();
    }

    /**
     * 动态计算模板当前状态（优先判断人工暂停/结束，再按时间区间判断）
     */
    private CouponTemplateStatus resolveTemplateStatus(CouponTemplate template, LocalDateTime now) {
        if (Objects.equals(template.getStatus(), CouponTemplateStatus.PAUSED.getCode())) {
            return CouponTemplateStatus.PAUSED;
        }
        if (Objects.equals(template.getStatus(), CouponTemplateStatus.ENDED.getCode())) {
            return CouponTemplateStatus.ENDED;
        }
        if (template.getIssueEndTime() != null && now.isAfter(template.getIssueEndTime())) {
            return CouponTemplateStatus.ENDED;
        }
        if (template.getIssueStartTime() != null && now.isBefore(template.getIssueStartTime())) {
            return CouponTemplateStatus.NOT_STARTED;
        }
        return CouponTemplateStatus.ACTIVE;
    }

    /**
     * 计算模板创建时的初始状态
     */
    private CouponTemplateStatus resolveInitialStatus(LocalDateTime issueStartTime, LocalDateTime issueEndTime, LocalDateTime now) {
        if (issueEndTime != null && now.isAfter(issueEndTime)) {
            return CouponTemplateStatus.ENDED;
        }
        if (issueStartTime != null && now.isBefore(issueStartTime)) {
            return CouponTemplateStatus.NOT_STARTED;
        }
        return CouponTemplateStatus.ACTIVE;
    }

    /**
     * 判断模板是否还有剩余库存（-1 表示无限库存）
     */
    private boolean hasStock(CouponTemplate template) {
        return template.getTotalStock() == null
                || template.getTotalStock() == -1
                || template.getIssuedStock() == null
                || template.getIssuedStock() < template.getTotalStock();
    }

    /**
     * 计算剩余库存数量
     */
    private Integer calculateRemainingStock(CouponTemplate template) {
        if (template.getTotalStock() == null || template.getTotalStock() == -1) {
            return -1;
        }
        int issuedStock = template.getIssuedStock() == null ? 0 : template.getIssuedStock();
        return Math.max(template.getTotalStock() - issuedStock, 0);
    }

    /**
     * 门槛金额归一化：代金券无门槛时默认补 0
     */
    private BigDecimal normalizeThreshold(Integer couponType, BigDecimal thresholdAmount) {
        if (CouponType.CASH.getCode() == couponType && thresholdAmount == null) {
            return BigDecimal.ZERO;
        }
        return thresholdAmount;
    }

    /**
     * 统一处理查询关键字与标题文本，避免空字符串和首尾空白造成的空指针与脏数据。
     */
    private String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /**
     * 解析并校验优惠券类型代码
     */
    private CouponType parseCouponType(Integer code) {
        try {
            return CouponType.of(code);
        } catch (IllegalArgumentException exception) {
            throw CouponErrorCode.TEMPLATE_INVALID.toException("优惠券类型不合法");
        }
    }

    /**
     * 解析并校验有效期类型代码
     */
    private CouponValidType parseValidType(Integer code) {
        try {
            return CouponValidType.of(code);
        } catch (IllegalArgumentException exception) {
            throw CouponErrorCode.TEMPLATE_INVALID.toException("有效期类型不合法");
        }
    }

    /**
     * 发放模式默认 NORMAL，兼容旧表和旧请求。
     */
    private CouponIssueMode parseIssueMode(String code) {
        try {
            return CouponIssueMode.of(code);
        } catch (IllegalArgumentException exception) {
            throw CouponErrorCode.TEMPLATE_INVALID.toException("发放模式不合法");
        }
    }

    /**
     * 内存分页构建器（适用于数据量不大的字典/配置类查询）
     */
    private PageResult<CouponTemplateListItemVO> buildPageResult(List<CouponTemplateListItemVO> items, Integer pageNum, Integer pageSize) {
        long page = normalizePage(pageNum);
        long size = normalizePageSize(pageSize);
        int fromIndex = (int) Math.min((page - 1) * size, items.size());
        int toIndex = (int) Math.min(fromIndex + size, items.size());
        return PageResult.<CouponTemplateListItemVO>builder()
                .items(items.subList(fromIndex, toIndex))
                .total((long) items.size())
                .page(page)
                .pageSize(size)
                .build();
    }

    /** 页码默认值保护 */
    private long normalizePage(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum.longValue();
    }

    /** 分页大小限制（默认10，最大100） */
    private long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10L;
        }
        return Math.min(pageSize, 100);
    }
}
