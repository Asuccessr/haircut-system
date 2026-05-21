package com.lin.ai.service;

import com.lin.ai.client.dto.UserCurrentInfoDTO;
import com.lin.ai.config.FeignTokenHolder;
import com.lin.ai.constant.AiToolContextConstants;
import com.lin.ai.domain.dto.AiChatRequest;
import com.lin.ai.domain.vo.AiHistoryMessage;
import com.lin.ai.domain.vo.AiRequestTrace;
import com.lin.ai.exception.AiBizException;
import com.lin.ai.exception.AiErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * AI 聊天核心服务类
 * <p>
 * 负责处理用户与 AI 助手的对话请求，包括：
 * </p>
 * <ul>
 *   <li>流式对话（SSE）：实时推送 AI 回复内容</li>
 *   <li>工具调用：集成 Spring AI Function Calling，支持查询服务、创建预约等</li>
 *   <li>会话管理：维护对话历史、用户记忆和配额控制</li>
 *   <li>审计日志：记录所有对话消息到数据库</li>
 * </ul>
 *
 * @author lin
 * @since 2026-05-20
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatService {

    /** 认证服务，用于获取当前登录用户信息 */
    private final AiAuthService authService;

    /** 配额服务，用于检查和控制用户的 AI 使用次数 */
    private final AiQuotaService quotaService;

    /** AI 聊天 Redis 服务，用于存储会话历史和草稿 */
    private final AiChatRedisService chatRedisService;

    /** AI 聊天审计服务，用于持久化对话消息 */
    private final AiChatAuditService chatAuditService;

    /** AI 使用日志服务，用于记录调用成功/失败日志 */
    private final AiUsageLogService usageLogService;

    /** AI 记忆服务，用于管理用户长期记忆摘要 */
    private final AiMemoryService memoryService;

    /** Spring AI 聊天模型，由 spring-ai-starter-model-openai 自动配置 */
    private final ChatModel chatModel;

    /** 工具回调提供者，注册了所有可供 AI 调用的业务工具 */
    private final ToolCallbackProvider toolCallbackProvider;

    /** 异步任务执行器，用于后台处理记忆总结等耗时操作 */
    private final TaskExecutor aiTaskExecutor;

    /**
     * 发起流式 AI 对话
     * <p>
     * 接收用户的聊天请求，在异步线程中处理对话逻辑，通过 SSE 实时推送响应。
     * 使用异步线程避免阻塞主线程，同时保持 RequestAttributes 上下文。
     * </p>
     *
     * @param request 聊天请求，包含消息内容和会话 ID（可选）
     * @return SSE 发射器，用于向客户端推送流式事件
     */
    public SseEmitter chat(AiChatRequest request) {
        SseEmitter emitter = new SseEmitter(0L);
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();

        // 在主线程（有 HttpServletRequest）时提取 Token，传入异步线程
        String authToken = null;
        if (requestAttributes instanceof ServletRequestAttributes servletAttrs) {
            authToken = servletAttrs.getRequest().getHeader("Authorization");
        }
        final String finalAuthToken = authToken;

        this.aiTaskExecutor.execute(() -> {
            if (requestAttributes != null) {
                RequestContextHolder.setRequestAttributes(requestAttributes);
            }
            try {
                doChat(request, emitter, finalAuthToken);
            }
            finally {
                RequestContextHolder.resetRequestAttributes();
            }
        });
        return emitter;
    }

    /**
     * 执行对话核心逻辑
     * <p>
     * 完整的对话处理流程：
     * </p>
     * <ol>
     *   <li>初始化会话和追踪信息</li>
     *   <li>验证用户身份和配额</li>
     *   <li>保存用户消息并加载历史对话</li>
     *   <li>构建 ChatClient 并调用 AI 模型（流式）</li>
     *   <li>处理 AI 响应片段并推送到前端</li>
     *   <li>保存 AI 回复和使用日志</li>
     *   <li>异步触发记忆总结</li>
     * </ol>
     *
     * @param request 聊天请求
     * @param emitter SSE 发射器
     */
    private void doChat(AiChatRequest request, SseEmitter emitter, String authToken) {
        String sessionId = StringUtils.hasText(request.getSessionId()) ? request.getSessionId() : randomId();
        String requestId = randomId();
        AiRequestTrace trace = null;
        try {
            // 1. 获取当前用户并初始化追踪信息
            UserCurrentInfoDTO currentUser = this.authService.getCurrentUser();
            trace = new AiRequestTrace(requestId, sessionId, currentUser.getId());
            this.chatRedisService.bindSessionToUser(sessionId, currentUser.getId());
            
            // 2. 检查并预留配额
            this.quotaService.reserveQuota(currentUser.getId());
            
            // 3. 发送会话建立事件
            sendEvent(emitter, "session", sessionPayload(sessionId, requestId));

            // 4. 保存用户消息并更新历史
            this.chatAuditService.saveUserMessage(trace, request.getMessage());
            List<AiHistoryMessage> history = new ArrayList<>(this.chatRedisService.getHistory(sessionId));
            AiHistoryMessage userMessage = AiHistoryMessage.builder()
                    .role("user")
                    .content(request.getMessage())
                    .createdAt(LocalDateTime.now())
                    .build();
            history.add(userMessage);
            this.chatRedisService.appendHistory(sessionId, userMessage);

            // 5. 获取用户记忆摘要
            String memorySummary = this.memoryService.getMemorySummary(currentUser.getId());
            
            // 6. 构建 ChatClient 并注册工具
            ChatClient chatClient = ChatClient.builder(this.chatModel)
                    .defaultTools(this.toolCallbackProvider)  // 注册所有可用工具（如查询服务、创建预约等）
                    .build();
            StringBuilder assistantTextBuilder = new StringBuilder();
            ChatResponseMetadata[] lastMetadata = new ChatResponseMetadata[1];

            // 7. 流式调用 AI 模型
            chatClient.prompt()
                    .messages(buildPromptMessages(history, memorySummary, currentUser))  // 构建提示词（系统消息 + 历史对话）
                    .toolContext(buildToolContext(trace, currentUser, authToken))  // 传递工具上下文（用户信息、追踪信息、Token）
                    .stream()  // 启用流式响应
                    .chatResponse()
                    .doOnNext(response -> handleStreamChunk(response, emitter, assistantTextBuilder, lastMetadata))  // 处理每个响应片段
                    .blockLast();  // 阻塞等待所有响应完成

            // 8. 验证并保存 AI 回复
            String assistantText = assistantTextBuilder.toString().trim();
            if (!StringUtils.hasText(assistantText)) {
                throw AiErrorCode.MODEL_RESPONSE_ERROR.toException();
            }
            this.chatAuditService.saveAssistantMessage(trace, assistantText);
            this.chatRedisService.appendHistory(sessionId, AiHistoryMessage.builder()
                    .role("assistant")
                    .content(assistantText)
                    .createdAt(LocalDateTime.now())
                    .build());
            
            // 9. 记录使用日志
            ChatResponseMetadata metadata = lastMetadata[0];
            this.usageLogService.logSuccess(trace, "customer_chat", "chat_response",
                    metadata == null ? null : metadata.getModel(),
                    metadata == null ? null : metadata.getUsage());
            
            // 10. 发送完成事件
            sendEvent(emitter, "done", sessionPayload(sessionId, requestId));
            emitter.complete();
            
            // 11. 异步触发记忆总结（不阻塞主流程）
            this.aiTaskExecutor.execute(() -> this.memoryService.summarizeIfNeeded(currentUser.getId(), sessionId));
        }
        catch (AiBizException exception) {
            // 业务异常：记录失败日志并返回错误信息
            if (trace != null) {
                this.usageLogService.logFailure(trace, "customer_chat", "chat_response", null, exception.getMessage());
            }
            safeSendError(emitter, exception.getCode(), exception.getMessage());
        }
        catch (Exception exception) {
            // 系统异常：记录详细日志并返回通用错误提示
            log.error("AI 对话处理失败, sessionId={}, requestId={}", sessionId, requestId, exception);
            if (trace != null) {
                this.usageLogService.logFailure(trace, "customer_chat", "chat_response", null, exception.getMessage());
            }
            safeSendError(emitter, 500, "AI 助手开小差了，请稍后重试");
        }
    }

    /**
     * 构建提示词消息列表
     * <p>
     * 将系统提示词、历史对话消息转换为 Spring AI 的 Message 对象列表。
     * 系统提示词包含角色设定、行为规则和用户上下文信息。
     * </p>
     *
     * @param history       历史对话消息列表
     * @param memorySummary 用户长期记忆摘要
     * @param currentUser   当前用户信息
     * @return Message 对象列表，按顺序包含系统消息和历史对话
     */
    private List<Message> buildPromptMessages(List<AiHistoryMessage> history, String memorySummary, UserCurrentInfoDTO currentUser) {
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(buildSystemPrompt(memorySummary, currentUser)));
        for (AiHistoryMessage historyMessage : history) {
            if ("assistant".equalsIgnoreCase(historyMessage.getRole())) {
                messages.add(new AssistantMessage(historyMessage.getContent()));
            }
            else {
                messages.add(new UserMessage(historyMessage.getContent()));
            }
        }
        return messages;
    }

    /**
     * 构建工具上下文
     * <p>
     * 将请求追踪信息和当前用户信息放入上下文 Map，供工具方法访问。
     * 工具方法可以通过 ToolContext 获取这些信息，用于权限校验和审计日志。
     * </p>
     *
     * @param trace       请求追踪信息（requestId、sessionId、userId）
     * @param currentUser 当前用户信息
     * @return 工具上下文 Map
     */
    private Map<String, Object> buildToolContext(AiRequestTrace trace, UserCurrentInfoDTO currentUser, String authToken) {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put(AiToolContextConstants.REQUEST_TRACE, trace);
        context.put(AiToolContextConstants.CURRENT_USER, currentUser);
        if (authToken != null && !authToken.isBlank()) {
            context.put(AiToolContextConstants.AUTH_TOKEN, authToken);
        }
        return context;
    }

    /**
     * 构建系统提示词
     * <p>
     * 定义 AI 助手的角色、行为规范和可用工具，并注入用户信息和记忆摘要。
     * 这是 AI 理解任务和约束的核心指令。
     * </p>
     *
     * @param memorySummary 用户长期记忆摘要
     * @param currentUser   当前用户信息
     * @return 系统提示词字符串
     */
    private String buildSystemPrompt(String memorySummary, UserCurrentInfoDTO currentUser) {
        String nickname = StringUtils.hasText(currentUser.getNickname())
                ? currentUser.getNickname()
                : currentUser.getUsername();
        return """
                你是理发预约系统里的中文客服助手，负责帮助用户查询服务、查看可预约时段、整理预约草稿，并在信息完整时代用户发起预约。
                规则：
                1. 涉及服务、分类、时间段、预约详情时，优先调用工具核实，不要猜。
                2. 当用户表达想预约时，主动收集 serviceId、appointmentDate、startTime、isHomeService。
                3. 如果 isHomeService=1，还要补齐地址和联系人信息；信息没齐时调用 draftAppointment。
                4. 信息齐全后调用 submitAppointmentDraft，再用自然语言告诉用户结果。
                5. 不要暴露工具名、内部接口、requestId 或 sessionId。
                6. 回复保持简洁、友好、专业。

                当前用户：%s
                长期记忆：%s
                当前时间：%s
                """.formatted(nickname,
                StringUtils.hasText(memorySummary) ? memorySummary : "暂无",
                LocalDateTime.now());
    }

    /**
     * 处理流式响应片段
     * <p>
     * 从 AI 响应中提取文本增量，追加到缓冲区并通过 SSE 推送到前端。
     * 同时保存最后一次响应的元数据（模型名称、Token 用量等）。
     * </p>
     *
     * @param response           AI 响应对象
     * @param emitter            SSE 发射器
     * @param assistantTextBuilder 完整回复文本构建器
     * @param lastMetadata       最后一次响应的元数据数组（用于传出）
     */
    private void handleStreamChunk(ChatResponse response, SseEmitter emitter, StringBuilder assistantTextBuilder,
                                   ChatResponseMetadata[] lastMetadata) {
        if (response.getMetadata() != null) {
            lastMetadata[0] = response.getMetadata();
        }
        if (response.getResult() == null || response.getResult().getOutput() == null) {
            return;
        }
        String delta = response.getResult().getOutput().getText();
        if (!StringUtils.hasText(delta)) {
            return;
        }
        assistantTextBuilder.append(delta);
        sendEvent(emitter, "delta", Map.of("content", delta));
    }

    /**
     * 发送 SSE 事件
     *
     * @param emitter   SSE 发射器
     * @param eventName 事件名称（session、delta、done、error）
     * @param data      事件数据对象
     * @throws com.lin.ai.exception.AiException 如果发送失败或连接已关闭
     */
    private void sendEvent(SseEmitter emitter, String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
        }
        catch (IOException | IllegalStateException exception) {
            throw AiErrorCode.SESSION_STREAM_ERROR.toException();
        }
    }

    /**
     * 安全发送错误事件并关闭连接
     * <p>
     * 尝试发送错误事件，如果失败则直接关闭连接并抛出异常。
     * </p>
     *
     * @param emitter SSE 发射器
     * @param code    错误码
     * @param message 错误消息
     */
    private void safeSendError(SseEmitter emitter, int code, String message) {
        try {
            sendEvent(emitter, "error", Map.of("code", code, "message", message));
            emitter.complete();
        }
        catch (Exception exception) {
            emitter.completeWithError(exception);
        }
    }

    /**
     * 构建会话载荷
     *
     * @param sessionId 会话 ID
     * @param requestId 请求 ID
     * @return 包含会话和请求 ID 的 Map
     */
    private Map<String, Object> sessionPayload(String sessionId, String requestId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sessionId", sessionId);
        payload.put("requestId", requestId);
        return payload;
    }

    /**
     * 生成随机 ID（去除连字符）
     *
     * @return 32 位随机字符串
     */
    private String randomId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
