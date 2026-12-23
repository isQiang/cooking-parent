package com.cooking.base.web;

/**
 * 安全响应头常量，由 SecurityHeadersFilter 统一写入每个响应。
 */
public final class ResponseHeaders {
    /** 请求追踪 id（UUID），便于日志排查 */
    public static final String REQUEST_ID = "X-Request-Id";
    /** 禁止浏览器 MIME 嗅探 */
    public static final String NO_SNIFF = "X-Content-Type-Options";
    /** 禁止被 iframe 嵌套（防点击劫持） */
    public static final String FRAME_OPTIONS = "X-Frame-Options";
    /** 禁用缓存（接口响应不落盘） */
    public static final String CACHE_CONTROL = "Cache-Control";

    private ResponseHeaders() {
    }
}