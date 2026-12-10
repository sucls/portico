package com.cycads.uaa.common.api;

/**
 * 统一响应体。
 *
 * @param code      业务状态码，0 表示成功
 * @param message   提示信息
 * @param data      业务数据
 * @param timestamp 服务端时间戳（毫秒）
 */
public record ApiResponse<T>(int code, String message, T data, long timestamp) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data, System.currentTimeMillis());
    }

    public static ApiResponse<Void> ok() {
        return new ApiResponse<>(0, "success", null, System.currentTimeMillis());
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null, System.currentTimeMillis());
    }
}
