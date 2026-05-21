package com.lin.ai.service;

import com.lin.ai.domain.po.AiUsageLog;
import com.lin.ai.domain.vo.AiRequestTrace;
import com.lin.ai.mapper.AiUsageLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AiUsageLogService {

    private final AiUsageLogMapper usageLogMapper;

    //记录登录成功的请求
    public void logSuccess(AiRequestTrace trace, String sceneType, String nodeName, String modelName, Usage usage) {
        this.usageLogMapper.insert(new AiUsageLog()
                .setRequestId(trace == null ? null : trace.getRequestId())
                .setSessionId(trace == null ? null : trace.getSessionId())
                .setUserId(trace == null ? null : trace.getUserId())
                .setSceneType(sceneType)
                .setNodeName(nodeName)
                .setModelName(modelName)
                .setSuccess(1)
                .setPromptTokens(usage == null ? null : usage.getPromptTokens())
                .setCompletionTokens(usage == null ? null : usage.getCompletionTokens())
                .setTotalTokens(usage == null ? null : usage.getTotalTokens())
                .setCreatedAt(LocalDateTime.now()));
    }

    //记录登录失败的请求
    public void logFailure(AiRequestTrace trace, String sceneType, String nodeName, String modelName, String errorMessage) {
        this.usageLogMapper.insert(new AiUsageLog()
                .setRequestId(trace == null ? null : trace.getRequestId())
                .setSessionId(trace == null ? null : trace.getSessionId())
                .setUserId(trace == null ? null : trace.getUserId())
                .setSceneType(sceneType)
                .setNodeName(nodeName)
                .setModelName(modelName)
                .setSuccess(0)
                .setErrorMessage(errorMessage)
                .setCreatedAt(LocalDateTime.now()));
    }
}
