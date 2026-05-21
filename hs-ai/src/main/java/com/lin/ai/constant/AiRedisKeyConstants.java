package com.lin.ai.constant;

public final class AiRedisKeyConstants {

    public static final String CHAT_HISTORY = "ai:chat:history:%s";
    public static final String CHAT_DRAFT = "ai:chat:draft:%s";
    public static final String CHAT_SESSION_META = "ai:chat:session:%s";
    public static final String CHAT_ACTIVE_SESSION = "ai:chat:active:%d";

    private AiRedisKeyConstants() {
    }
}
