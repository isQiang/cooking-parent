package com.cooking.common.exception;

/**
 * 业务异常：服务层用它表达「可预期的失败」（参数不合法 / 未授权 / 资源不存在 / 达到上限等）。
 * 由 GlobalExceptionHandler 统一捕获并转成 {@link com.cooking.common.api.ApiResponse}，
 * code 原样透出给前端，message 直接用于用户提示。
 */
public class BusinessException extends RuntimeException {
    /** 业务错误码（0 以外的值，常见 400/401/403/404/429/500） */
    private final int code;

    /**
     * @param code    业务错误码
     * @param message 面向用户的提示文案
     */
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    /** 业务错误码 */
    public int code() {
        return code;
    }
}