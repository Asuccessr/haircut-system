package com.lin.ai.constant;

public final class AiToolContextConstants {

    public static final String REQUEST_TRACE = "requestTrace";
    public static final String CURRENT_USER = "currentUser";
    /** 原始 Authorization header，用于在 Tool Calling 异步线程中转发给下游服务 */
    public static final String AUTH_TOKEN = "authToken";

    private AiToolContextConstants() {
    }
}
