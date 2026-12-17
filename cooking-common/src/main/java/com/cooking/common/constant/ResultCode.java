package com.cooking.common.constant;

public enum ResultCode {
    SUCCESS(0, "success"), BAD_REQUEST(400, "请求参数不合法"), UNAUTHORIZED(401, "未授权"), TOO_MANY_REQUESTS(429, "请求过于频繁"), SERVER_ERROR(500, "服务器内部错误");
    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int code() {
        return code;
    }

    public String message() {
        return message;
    }
}
