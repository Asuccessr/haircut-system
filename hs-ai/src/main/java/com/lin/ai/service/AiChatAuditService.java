package com.lin.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.ai.domain.po.AiChatMessage;
import com.lin.ai.domain.vo.AiRequestTrace;
import com.lin.ai.mapper.AiChatMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * AI 聊天审计服务类
 * <p>
 * 负责记录 AI 对话过程中的所有消息，包括用户消息、AI 回复和工具调用结果。
 * 所有消息都会持久化到数据库，用于后续审计、问题排查和对话历史查询。
 * </p>
 *
 * @author lin
 * @since 2026-05-20
 */
@Service
@RequiredArgsConstructor
public class AiChatAuditService {

    /** 消息内容最大长度，超过此长度的内容会被截断 */
    private static final int CONTENT_MAX_LENGTH = 4000;

    /** AI 聊天消息 Mapper，用于数据库操作 */
    private final AiChatMessageMapper chatMessageMapper;

    /** JSON 序列化工具，用于将对象转换为 JSON 字符串 */
    private final ObjectMapper objectMapper;

    /**
     * 保存用户消息
     * <p>
     * 记录用户发送给 AI 的文本消息到数据库。
     * </p>
     *
     * @param trace   请求追踪信息，包含 requestId、sessionId、userId 等
     * @param content 用户消息内容
     */
    public void saveUserMessage(AiRequestTrace trace, String content) {
        saveMessage(trace, "user", "TEXT", content, null);
    }

    /**
     * 保存 AI 助手消息
     * <p>
     * 记录 AI 返回给用户的文本回复到数据库。
     * </p>
     *
     * @param trace   请求追踪信息，包含 requestId、sessionId、userId 等
     * @param content AI 回复内容
     */
    public void saveAssistantMessage(AiRequestTrace trace, String content) {
        saveMessage(trace, "assistant", "TEXT", content, null);
    }

    /**
     * 保存工具调用消息
     * <p>
     * 记录 AI 调用工具的过程和结果，包括工具名称和返回数据（JSON 格式）。
     * 用于审计工具执行情况和问题排查。
     * </p>
     *
     * @param trace    请求追踪信息，包含 requestId、sessionId、userId 等
     * @param toolName 被调用的工具名称
     * @param content  工具返回的数据对象，会自动序列化为 JSON 字符串
     */
    public void saveToolMessage(AiRequestTrace trace, String toolName, Object content) {
        saveMessage(trace, "tool", "TOOL", toJson(content), toolName);
    }

    /**
     * 统一保存聊天消息到数据库
     * <p>
     * 构建 AiChatMessage 对象并插入数据库，如果 trace 为空则跳过保存。
     * 消息内容会自动截断到最大长度限制。
     * </p>
     *
     * @param trace       请求追踪信息
     * @param role        消息角色：user（用户）、assistant（AI）、tool（工具）
     * @param messageType 消息类型：TEXT（文本）、TOOL（工具调用）
     * @param content     消息内容
     * @param toolName    工具名称（仅工具消息需要）
     */
    private void saveMessage(AiRequestTrace trace, String role, String messageType, String content, String toolName) {
        if (trace == null) {
            return;
        }
        AiChatMessage message = new AiChatMessage()
                .setRequestId(trace.getRequestId())
                .setSessionId(trace.getSessionId())
                .setUserId(trace.getUserId())
                .setRole(role)
                .setMessageType(messageType)
                .setMessageSeq(trace.nextSequence())
                .setContent(truncate(content))
                .setToolName(toolName)
                .setCreatedAt(LocalDateTime.now());
        try {
            this.chatMessageMapper.insert(message);
        } catch (DuplicateKeyException ignored) {
            // 重试场景下消息已存在，跳过
        }
    }

    /**
     * 将对象序列化为 JSON 字符串
     * <p>
     * 使用 Jackson ObjectMapper 进行序列化，如果序列化失败则返回对象的 toString() 结果。
     * </p>
     *
     * @param content 要序列化的对象
     * @return JSON 字符串，如果对象为 null 则返回 null，序列化失败则返回 toString() 结果
     */
    private String toJson(Object content) {
        if (content == null) {
            return null;
        }
        try {
            return this.objectMapper.writeValueAsString(content);
        }
        catch (JsonProcessingException exception) {
            return String.valueOf(content);
        }
    }

    /**
     * 截断超长内容
     * <p>
     * 如果内容长度超过 {@link #CONTENT_MAX_LENGTH}，则截取前 4000 个字符，
     * 防止数据库字段溢出和存储过大内容。
     * </p>
     *
     * @param content 原始内容
     * @return 截断后的内容，如果内容为 null 或未超限则原样返回
     */
    private String truncate(String content) {
        if (content == null || content.length() <= CONTENT_MAX_LENGTH) {
            return content;
        }
        return content.substring(0, CONTENT_MAX_LENGTH);
    }
}
