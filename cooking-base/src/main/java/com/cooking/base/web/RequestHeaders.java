package com.cooking.base.web;

/**
 * 认证接口专用请求头常量。
 * 三个头配合 HMAC-SHA256 签名校验（见 RequestSecurityService），防止认证接口被重放 / 滥用。
 */
public final class RequestHeaders {
    /** 请求签名：HMAC-SHA256(secret, timestamp + "\n" + nonce + "\n" + requestPath) 的十六进制 */
    public static final String SIGN = "X-Cooking-Sign";
    /** 请求时间戳（秒级），服务端限制 ±5 分钟时间窗 */
    public static final String TIMESTAMP = "X-Cooking-Timestamp";
    /** 随机字符串（16~128 位），5 分钟内只能使用一次 */
    public static final String NONCE = "X-Cooking-Nonce";

    private RequestHeaders() {
    }
}