package com.lin.ai.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.ai.constant.AiRedisKeyConstants;
import com.lin.ai.domain.vo.AiAppointmentDraftState;
import com.lin.ai.domain.vo.AiHistoryMessage;
import com.lin.ai.domain.vo.AiSessionMeta;
import com.lin.ai.exception.AiErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * AI 聊天 Redis 缓存服务类
 * <p>
 * 负责管理 AI 对话相关的 Redis 缓存数据，包括：
 * </p>
 * <ul>
 *   <li>会话元数据：用户与 sessionId 的绑定关系</li>
 *   <li>对话历史：用户和 AI 的消息记录列表</li>
 *   <li>预约草稿：用户在对话过程中逐步补齐的预约信息</li>
 *   <li>活跃会话：用户最近使用的会话 ID</li>
 * </ul>
 * <p>
 * 所有缓存数据的 TTL 统一为 30 天，过期后自动清理。
 * </p>
 *
 * @author lin
 * @since 2026-05-20
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatRedisService {

    /** 会话数据有效期：30 天 */
    private static final Duration SESSION_TTL = Duration.ofDays(30);

    /** Redis 字符串操作模板 */
    private final StringRedisTemplate stringRedisTemplate;

    /** JSON 序列化工具，用于对象与字符串的转换 */
    private final ObjectMapper objectMapper;

    /**
     * 绑定会话到用户
     * <p>
     * 建立用户 ID 与会话 ID 的关联关系，并校验会话归属权：
     * </p>
     * <ul>
     *   <li>如果会话已存在且属于其他用户，抛出权限异常</li>
     *   <li>更新会话元数据（userId、updatedAt）</li>
     *   <li>设置用户的活跃会话为当前 sessionId</li>
     * </ul>
     *
     * @param sessionId 会话 ID
     * @param userId    用户 ID
     */
    public void bindSessionToUser(String sessionId, Long userId) {
        AiSessionMeta meta = getSessionMeta(sessionId);
        if (meta != null && !Objects.equals(meta.getUserId(), userId)) {
            throw AiErrorCode.SESSION_FORBIDDEN.toException();
        }
        saveSessionMeta(sessionId, AiSessionMeta.builder()
                .userId(userId)
                .updatedAt(LocalDateTime.now())
                .build());
        this.stringRedisTemplate.opsForValue().set(activeSessionKey(userId), sessionId, SESSION_TTL);
    }

    /**
     * 获取用户的活跃会话 ID
     * <p>
     * 查询用户最近使用的会话 ID，用于快速恢复对话上下文。
     * </p>
     *
     * @param userId 用户 ID
     * @return 活跃会话 ID，如果不存在则返回 null
     */
    public String getActiveSession(Long userId) {
        return this.stringRedisTemplate.opsForValue().get(activeSessionKey(userId));
    }

    /**
     * 获取会话历史消息列表
     * <p>
     * 从 Redis 中读取指定会话的所有历史消息，按时间顺序排列。
     * 如果会话不存在或解析失败，返回空列表。
     * </p>
     *
     * @param sessionId 会话 ID
     * @return 历史消息列表
     */
    public List<AiHistoryMessage> getHistory(String sessionId) {
        return readValue(historyKey(sessionId), new TypeReference<>() {
        }, Collections.emptyList());
    }

    /**
     * 追加历史消息
     * <p>
     * 将新消息添加到会话历史列表末尾，并重新写入 Redis。
     * 采用"读取-追加-写入"的方式，保证消息顺序性。
     * </p>
     *
     * @param sessionId 会话 ID
     * @param message   要追加的消息对象
     */
    public void appendHistory(String sessionId, AiHistoryMessage message) {
        List<AiHistoryMessage> history = new ArrayList<>(getHistory(sessionId));
        history.add(message);
        writeValue(historyKey(sessionId), history);
    }

    /**
     * 统计短期消息数量
     * <p>
     * 返回会话历史中的消息总数（包括 user、assistant、tool 等所有类型）。
     * 用于判断是否需要进行记忆总结。
     * </p>
     *
     * @param sessionId 会话 ID
     * @return 消息总数
     */
    public long countShortTermMessages(String sessionId) {
        return getHistory(sessionId).size();
    }

    /**
     * 统计用户和助手消息数量
     * <p>
     * 仅统计 role 为 "user" 或 "assistant" 的消息数量，排除工具调用消息。
     * 用于更精确地评估对话轮次，决定是否触发记忆总结。
     * </p>
     * <p>
     * 过滤逻辑：
     * </p>
     * <ol>
     *   <li>过滤掉 role 为空的消息</li>
     *   <li>只保留 role 为 "user" 或 "assistant" 的消息（忽略大小写）</li>
     *   <li>统计符合条件的消息数量</li>
     * </ol>
     *
     * @param sessionId 会话 ID
     * @return 用户和助手消息的总数
     */
    public long countUserAndAssistantMessages(String sessionId) {
        return getHistory(sessionId).stream()
                .filter(message -> StringUtils.hasText(message.getRole()))  // 过滤掉 role 为空的消息
                .filter(message -> "user".equalsIgnoreCase(message.getRole())  // 只保留 user 消息
                        || "assistant".equalsIgnoreCase(message.getRole()))  // 或 assistant 消息
                .count();
    }

    /**
     * 清空会话历史
     * <p>
     * 删除 Redis 中指定会话的所有历史消息。
     * 通常在会话重置或用户主动清除历史记录时调用。
     * </p>
     *
     * @param sessionId 会话 ID
     */
    public void clearHistory(String sessionId) {
        this.stringRedisTemplate.delete(historyKey(sessionId));
    }

    /**
     * 获取预约草稿
     * <p>
     * 从 Redis 中读取指定会话的预约草稿状态。
     * 如果草稿不存在或解析失败，返回 null。
     * </p>
     *
     * @param sessionId 会话 ID
     * @return 预约草稿状态对象，不存在则返回 null
     */
    public AiAppointmentDraftState getDraft(String sessionId) {
        return readValue(draftKey(sessionId), new TypeReference<>() {
        }, null);
    }

    /**
     * 保存预约草稿
     * <p>
     * 将预约草稿状态序列化后存入 Redis，TTL 为 30 天。
     * 每次保存会覆盖之前的草稿数据。
     * </p>
     *
     * @param sessionId  会话 ID
     * @param draftState 预约草稿状态对象
     */
    public void saveDraft(String sessionId, AiAppointmentDraftState draftState) {
        writeValue(draftKey(sessionId), draftState);
    }

    /**
     * 清空预约草稿
     * <p>
     * 删除 Redis 中指定会话的预约草稿数据。
     * 通常在预约提交成功后调用，避免遗留无效草稿。
     * </p>
     *
     * @param sessionId 会话 ID
     */
    public void clearDraft(String sessionId) {
        this.stringRedisTemplate.delete(draftKey(sessionId));
    }

    /**
     * 获取会话元数据
     *
     * @param sessionId 会话 ID
     * @return 会话元数据对象，不存在则返回 null
     */
    private AiSessionMeta getSessionMeta(String sessionId) {
        return readValue(sessionMetaKey(sessionId), new TypeReference<>() {
        }, null);
    }

    /**
     * 保存会话元数据
     *
     * @param sessionId   会话 ID
     * @param sessionMeta 会话元数据对象
     */
    private void saveSessionMeta(String sessionId, AiSessionMeta sessionMeta) {
        writeValue(sessionMetaKey(sessionId), sessionMeta);
    }

    /**
     * 从 Redis 读取并反序列化对象
     * <p>
     * 通用的 Redis 读取方法，支持任意类型的对象反序列化。
     * 如果键不存在、值为空或解析失败，返回默认值。
     * </p>
     *
     * @param key           Redis 键名
     * @param typeReference 类型引用，用于泛型反序列化
     * @param defaultValue  默认值（解析失败时返回）
     * @param <T>           目标类型
     * @return 反序列化后的对象，失败时返回 defaultValue
     */
    private <T> T readValue(String key, TypeReference<T> typeReference, T defaultValue) {
        String value = this.stringRedisTemplate.opsForValue().get(key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            T result = this.objectMapper.readValue(value, typeReference);
            if (result == null && CollectionUtils.isEmpty((List<?>) defaultValue)) {
                return defaultValue;
            }
            return result == null ? defaultValue : result;
        }
        catch (Exception exception) {
            log.warn("解析 redis 中的 AI 会话数据失败, key={}", key, exception);
            return defaultValue;
        }
    }

    /**
     * 将对象序列化后写入 Redis
     * <p>
     * 通用的 Redis 写入方法，将对象序列化为 JSON 字符串并存入 Redis，
     * 同时设置 TTL 为 30 天。
     * </p>
     *
     * @param key   Redis 键名
     * @param value 要存储的对象
     * @throws IllegalStateException 如果序列化或写入失败
     */
    private void writeValue(String key, Object value) {
        try {
            this.stringRedisTemplate.opsForValue()
                    .set(key, this.objectMapper.writeValueAsString(value), SESSION_TTL);
        }
        catch (Exception exception) {
            throw new IllegalStateException("写入 AI 会话缓存失败", exception);
        }
    }

    /**
     * 构建历史消息的 Redis 键名
     *
     * @param sessionId 会话 ID
     * @return Redis 键名（格式：ai:chat:history:{sessionId}）
     */
    private String historyKey(String sessionId) {
        return AiRedisKeyConstants.CHAT_HISTORY.formatted(sessionId);
    }

    /**
     * 构建预约草稿的 Redis 键名
     *
     * @param sessionId 会话 ID
     * @return Redis 键名（格式：ai:chat:draft:{sessionId}）
     */
    private String draftKey(String sessionId) {
        return AiRedisKeyConstants.CHAT_DRAFT.formatted(sessionId);
    }

    /**
     * 构建会话元数据的 Redis 键名
     *
     * @param sessionId 会话 ID
     * @return Redis 键名（格式：ai:chat:session:meta:{sessionId}）
     */
    private String sessionMetaKey(String sessionId) {
        return AiRedisKeyConstants.CHAT_SESSION_META.formatted(sessionId);
    }

    /**
     * 构建活跃会话的 Redis 键名
     *
     * @param userId 用户 ID
     * @return Redis 键名（格式：ai:chat:active:session:{userId}）
     */
    private String activeSessionKey(Long userId) {
        return AiRedisKeyConstants.CHAT_ACTIVE_SESSION.formatted(userId);
    }
}
