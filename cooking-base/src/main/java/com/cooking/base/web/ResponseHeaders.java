package com.cooking.base.web;

public final class ResponseHeaders {
    public static final String REQUEST_ID = "X-Request-Id";
    public static final String NO_SNIFF = "X-Content-Type-Options";
    public static final String FRAME_OPTIONS = "X-Frame-Options";
    public static final String CACHE_CONTROL = "Cache-Control";

    private ResponseHeaders() {
    }
}
