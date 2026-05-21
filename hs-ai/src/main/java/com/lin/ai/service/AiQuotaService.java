package com.lin.ai.service;

import com.lin.ai.domain.po.AiUserQuota;
import com.lin.ai.exception.AiErrorCode;
import com.lin.ai.mapper.AiUserQuotaMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;

/**
 * AI 配额管理服务类
 * <p>
 * 负责管理用户的 AI 对话配额，包括：
 * </p>
 * <ul>
 *   <li>按月分配对话次数配额（默认每月 20 次）</li>
 *   <li>预留配额：在对话前检查并扣减可用次数</li>
 *   <li>查询当前配额使用情况</li>
 *   <li>自动初始化新用户或新月份的配额记录</li>
 * </ul>
 * <p>
 * 配额表以 userId + quotaMonth 为唯一索引，支持并发场景下的安全初始化。
 * </p>
 *
 * @author lin
 * @since 2026-05-20
 */
@Service
@RequiredArgsConstructor
public class AiQuotaService {

    /** 默认每月对话次数配额 */
    private static final int DEFAULT_CHAT_LIMIT = 200;

    /** AI 用户配额 Mapper，用于数据库操作 */
    private final AiUserQuotaMapper quotaMapper;

    /**
     * 预留对话配额
     * <p>
     * 在用户发起 AI 对话前调用，检查当月配额是否充足并扣减一次使用次数。
     * 如果配额已用完则抛出异常，阻止对话继续。
     * </p>
     * <p>
     * 流程：
     * </p>
     * <ol>
     *   <li>确保当前月份的配额记录存在（不存在则创建）</li>
     *   <li>原子性地增加 chat_used 字段（chat_used < chat_limit 时才成功）</li>
     *   <li>如果更新失败（返回 0），说明配额已用完，抛出异常</li>
     *   <li>返回最新的配额信息</li>
     * </ol>
     *
     * @param userId 用户 ID
     * @return 最新的配额信息对象
     */
    public AiUserQuota reserveQuota(Long userId) {
        String quotaMonth = YearMonth.now().toString();
        ensureQuotaRow(userId, quotaMonth);
        int updated = this.quotaMapper.incrementChatUsedIfAvailable(userId, quotaMonth);
        if (updated <= 0) {
            throw AiErrorCode.QUOTA_EXCEEDED.toException();
        }
        return this.quotaMapper.selectByUserAndMonth(userId, quotaMonth);
    }

    /**
     * 获取当前用户的配额信息
     * <p>
     * 查询用户当月的配额使用情况，包括总配额、已用次数、剩余次数等。
     * 如果配额记录不存在则自动创建。
     * </p>
     *
     * @param userId 用户 ID
     * @return 当前月份的配额信息对象
     */
    public AiUserQuota getCurrentQuota(Long userId) {
        String quotaMonth = YearMonth.now().toString();
        ensureQuotaRow(userId, quotaMonth);
        return this.quotaMapper.selectByUserAndMonth(userId, quotaMonth);
    }

    /**
     * 确保配额记录存在
     * <p>
     * 检查指定用户和月份的配额记录是否存在，如果不存在则创建新记录。
     * 新记录的初始配额为 {@link #DEFAULT_CHAT_LIMIT}，已用次数为 0。
     * </p>
     * <p>
     * <strong>并发处理：</strong>
     * 在高并发场景下，多个请求可能同时检测到记录不存在并尝试插入。
     * 由于数据库有唯一索引（userId + quotaMonth），只有一个请求能成功插入，
     * 其他请求会抛出 DuplicateKeyException，此时直接忽略异常即可，
     * 因为记录已经被其他线程创建成功。
     * </p>
     *
     * @param userId     用户 ID
     * @param quotaMonth 配额月份（格式：YYYY-MM）
     */
    private void ensureQuotaRow(Long userId, String quotaMonth) {
        AiUserQuota quota = this.quotaMapper.selectByUserAndMonth(userId, quotaMonth);
        if (quota != null) {
            return;
        }
        // 创建新的配额记录
        AiUserQuota newQuota = new AiUserQuota()
                .setUserId(userId)
                .setQuotaMonth(quotaMonth)
                .setChatLimit(DEFAULT_CHAT_LIMIT)  // 设置月度配额上限（20 次）
                .setChatUsed(0)  // 初始化已用次数为 0
                .setCreatedAt(LocalDateTime.now())
                .setUpdatedAt(LocalDateTime.now());
        try {
            this.quotaMapper.insert(newQuota);
        }
        catch (DuplicateKeyException exception) {
            // 并发场景下已有记录创建成功时，直接复用即可。
        }
    }
}
