package com.cooking.common.api;

/**
 * 统一 API 响应包装，与小程序 services/http.ts 的 ApiResponse 约定一致：
 * code === 0 表示成功，非 0 时前端取 message 提示用户。
 *
 * @param code    业务状态码：0 成功；400 参数错误；401 未授权；404 不存在；429 限流；500 服务器错误
 * @param message 提示信息，成功时固定为 "success"
 * @param data    业务数据，失败或无返回内容时为 null
 * @param <T>     业务数据类型
 */
public record ApiResponse<T>(int code, String message, T data) {

    /**
     * 成功响应（携带业务数据）。
     *
     * @param data 业务数据，可为 null
     * @param <T>  业务数据类型
     * @return code=0 的响应
     */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data);
    }

    /**
     * 成功响应（无业务数据，如删除 / 开关类操作）。
     *
     * @return code=0、data=null 的响应
     */
    public static ApiResponse<Void> ok() {
        return ok(null);
    }

    /**
     * 失败响应。
     *
     * @param code    业务错误码（见 {@link com.cooking.common.constant.ResultCode}）
     * @param message 面向用户的错误提示
     * @param <T>     业务数据类型（失败时 data 恒为 null）
     * @return 携带错误码与提示的响应
     */
    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}