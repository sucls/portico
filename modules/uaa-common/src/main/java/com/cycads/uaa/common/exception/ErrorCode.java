package com.cycads.uaa.common.exception;

/**
 * 通用错误码。与 HTTP 状态码解耦，便于前端统一处理。
 */
public enum ErrorCode {

    BAD_REQUEST(40000, "请求参数不合法"),
    UNAUTHORIZED(40100, "未认证或认证已过期"),
    FORBIDDEN(40300, "无权访问该资源"),
    NOT_FOUND(40400, "资源不存在"),
    CONFLICT(40900, "资源状态冲突"),
    INTERNAL_ERROR(50000, "服务内部错误");

    private final int code;
    private final String defaultMessage;

    ErrorCode(int code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
