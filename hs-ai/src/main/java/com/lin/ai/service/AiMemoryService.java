package com.lin.ai.service;

import com.lin.ai.domain.po.AiUserMemory;
import com.lin.ai.domain.po.AiUserQuota;
import com.lin.ai.domain.vo.AiAppointmentDraftState;
import com.lin.ai.domain.vo.AiMemoryProfileVO;
import com.lin.ai.domain.vo.AiRequestTrace;
import com.lin.ai.mapper.AiUserMemoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiMemoryService {

    private static final int SUMMARY_TRIGGER_MESSAGE_COUNT = 20;

    private final AiAuthService authService;
    private final AiUserMemoryMapper userMemoryMapper;
    private final AiQuotaService quotaService;
    private final AiChatRedisService chatRedisService;
    private final AiAppointmentDraftService appointmentDraftService;
    private final AiUsageLogService usageLogService;
    private final ChatModel chatModel;

    public String getMemorySummary(Long userId) {
        AiUserMemory userMemory = this.userMemoryMapper.selectByUserId(userId);
        return userMemory == null ? null : userMemory.getMemorySummary();
    }

    public AiMemoryProfileVO getMemoryProfile() {
        Long userId = this.authService.getCurrentUser().getId();
        return getMemoryProfile(userId);
    }

    public AiMemoryProfileVO getMemoryProfile(Long userId) {
        AiUserMemory userMemory = this.userMemoryMapper.selectByUserId(userId);
        AiUserQuota userQuota = this.quotaService.getCurrentQuota(userId);
        String sessionId = this.chatRedisService.getActiveSession(userId);
        AiAppointmentDraftState draftState = StringUtils.hasText(sessionId)
                ? this.chatRedisService.getDraft(sessionId)
                : null;
        long shortTermMessageCount = StringUtils.hasText(sessionId)
                ? this.chatRedisService.countShortTermMessages(sessionId)
                : 0L;
        return AiMemoryProfileVO.builder()
                .sessionId(sessionId)
                .memorySummary(userMemory == null ? null : userMemory.getMemorySummary())
                .monthlyQuota(userQuota.getChatLimit())
                .usedQuota(userQuota.getChatUsed())
                .remainingQuota(Math.max(userQuota.getChatLimit() - userQuota.getChatUsed(), 0))
                .shortTermMessageCount(shortTermMessageCount)
                .draft(this.appointmentDraftService.buildDraftView(draftState))
                .lastSummarizedAt(userMemory == null ? null : userMemory.getLastSummarizedAt())
                .build();
    }

    public void summarizeIfNeeded(Long userId, String sessionId) {
        if (this.chatRedisService.countUserAndAssistantMessages(sessionId) < SUMMARY_TRIGGER_MESSAGE_COUNT) {
            return;
        }
        List<com.lin.ai.domain.vo.AiHistoryMessage> history = this.chatRedisService.getHistory(sessionId);
        if (history.isEmpty()) {
            return;
        }
        AiRequestTrace trace = new AiRequestTrace(randomId(), sessionId, userId);
        try {
            ChatClient chatClient = ChatClient.create(this.chatModel);
            ChatResponse response = chatClient.prompt()
                    .messages(List.of(new UserMessage(buildSummaryPrompt(userId, history))))
                    .system("""
                            你是对话记忆整理助手。
                            请把用户和预约助手的最近一段对话压缩成中文记忆摘要，保留：
                            1. 用户偏好与常见需求
                            2. 已经明确的服务、商家、时间倾向
                            3. 需要继续跟进的约束条件
                            不要编造，不要复述无关寒暄，控制在 5 句以内。
                            """)
                    .call()
                    .chatResponse();
            String summary = response.getResult().getOutput().getText();
            if (!StringUtils.hasText(summary)) {
                return;
            }
            upsertMemory(userId, summary);
            this.chatRedisService.clearHistory(sessionId);
            ChatResponseMetadata metadata = response.getMetadata();
            this.usageLogService.logSuccess(trace, "memory_summary", "memory_summary",
                    metadata == null ? null : metadata.getModel(),
                    metadata == null ? null : metadata.getUsage());
        }
        catch (Exception exception) {
            log.warn("AI 记忆总结失败, userId={}, sessionId={}", userId, sessionId, exception);
            this.usageLogService.logFailure(trace, "memory_summary", "memory_summary", null, exception.getMessage());
        }
    }

    private void upsertMemory(Long userId, String summary) {
        AiUserMemory userMemory = this.userMemoryMapper.selectByUserId(userId);
        LocalDateTime now = LocalDateTime.now();
        if (userMemory == null) {
            this.userMemoryMapper.insert(new AiUserMemory()
                    .setUserId(userId)
                    .setMemorySummary(summary)
                    .setLastSummarizedAt(now)
                    .setCreatedAt(now)
                    .setUpdatedAt(now));
            return;
        }
        userMemory.setMemorySummary(summary);
        userMemory.setLastSummarizedAt(now);
        userMemory.setUpdatedAt(now);
        this.userMemoryMapper.updateById(userMemory);
    }

    private String buildSummaryPrompt(Long userId, List<com.lin.ai.domain.vo.AiHistoryMessage> history) {
        String existingSummary = getMemorySummary(userId);
        String transcript = history.stream()
                .map(message -> ("assistant".equalsIgnoreCase(message.getRole()) ? "助手" : "用户")
                        + "：" + message.getContent())
                .collect(Collectors.joining("\n"));
        return """
                已有长期记忆：
                %s

                最近对话：
                %s
                """.formatted(StringUtils.hasText(existingSummary) ? existingSummary : "暂无", transcript);
    }

    private String randomId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
