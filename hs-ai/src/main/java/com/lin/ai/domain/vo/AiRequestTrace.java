package com.lin.ai.domain.vo;

import lombok.Getter;

import java.util.concurrent.atomic.AtomicInteger;

@Getter
public class AiRequestTrace {

    private final String requestId;
    private final String sessionId;
    private final Long userId;
    private final AtomicInteger sequence = new AtomicInteger(0);

    public AiRequestTrace(String requestId, String sessionId, Long userId) {
        this.requestId = requestId;
        this.sessionId = sessionId;
        this.userId = userId;
    }

    public int nextSequence() {
        return this.sequence.incrementAndGet();
    }
}
