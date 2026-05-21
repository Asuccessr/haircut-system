package com.lin.ai.exception;

public enum AiErrorCode {

    USER_NOT_LOGIN(40101, "请先登录后再使用 AI 助手", 401),
    SESSION_FORBIDDEN(40301, "会话不属于当前用户", 403),
    QUOTA_EXCEEDED(42901, "本月 AI 对话次数已用完", 429),
    REMOTE_SERVICE_ERROR(50201, "关联服务暂时不可用", 502),
    MODEL_RESPONSE_ERROR(50202, "AI 模型响应失败，请稍后重试", 502),
    INVALID_TOOL_ARGUMENT(40021, "工具调用参数不完整", 400),
    INVALID_APPOINTMENT_DRAFT(40022, "预约草稿信息不完整", 400),
    INVALID_HOME_SERVICE(40023, "该服务不支持上门预约", 400),
    SESSION_STREAM_ERROR(50021, "会话流已中断", 500);

    private final int code;
    private final String message;
    private final int httpStatus;

    AiErrorCode(int code, String message, int httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public AiBizException toException() {
        return new AiBizException(this.code, this.message, this.httpStatus);
    }

    public AiBizException toException(String customMessage) {
        return new AiBizException(this.code, customMessage, this.httpStatus);
    }
}
