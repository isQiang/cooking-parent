package com.cooking.base.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 接口输入输出日志过滤器：仅处理 /api/** 接口请求，
 * 请求完成后在控制台输出请求方法、路径、查询参数、请求体，
 * 以及响应状态码、响应体与耗时；multipart 上传不缓存请求体，仅记录元信息。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiLogFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(ApiLogFilter.class);
    /** 单条日志中请求体 / 响应体的最大字符数，超出部分截断 */
    private static final int MAX_BODY_LOG_LENGTH = 4000;
    /** 请求体最大缓存字节数，避免大请求占满内存 */
    private static final int MAX_REQUEST_CACHE_BYTES = 64 * 1024;

    /**
     * 仅拦截接口路径（/api/**），静态资源（/uploads/**）与 actuator 不记录。
     *
     * @param request 当前请求
     * @return true 表示跳过日志记录
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }

    /**
     * 包装请求 / 响应以缓存请求体与响应体，执行完成后输出输入输出日志。
     *
     * @param request  当前请求
     * @param response 当前响应
     * @param chain    过滤器链
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean multipart = isMultipart(request);
        HttpServletRequest requestToUse = multipart
                ? request
                : new ContentCachingRequestWrapper(request, MAX_REQUEST_CACHE_BYTES);
        ContentCachingResponseWrapper responseToUse = new ContentCachingResponseWrapper(response);
        long start = System.nanoTime();
        try {
            chain.doFilter(requestToUse, responseToUse);
        } catch (IOException | ServletException | RuntimeException e) {
            log.error("[API-ERR] {} {} 处理异常: {}", request.getMethod(), fullUrl(request), e.getMessage(), e);
            throw e;
        } finally {
            try {
                long costMs = (System.nanoTime() - start) / 1_000_000;
                logRequest(requestToUse, multipart);
                logResponse(responseToUse, request, costMs);
            } finally {
                // 缓存响应体必须回写给客户端，否则响应内容会丢失
                responseToUse.copyBodyToResponse();
            }
        }
    }

    /**
     * 输出请求日志：方法、路径（含查询参数）、客户端 IP、Content-Type、请求体。
     *
     * @param request   请求（非 multipart 时为 ContentCachingRequestWrapper）
     * @param multipart 是否 multipart 请求
     */
    private void logRequest(HttpServletRequest request, boolean multipart) {
        String body;
        if (multipart) {
            body = "[multipart/form-data, contentLength=" + request.getContentLengthLong() + "]";
        } else if (request instanceof ContentCachingRequestWrapper wrapper) {
            byte[] cached = wrapper.getContentAsByteArray();
            // 请求被提前拒绝（如 401）时 Controller 尚未读取请求体，此处补读一次便于排查
            if (cached.length == 0 && mayHaveBody(request)) {
                try {
                    cached = wrapper.getInputStream().readAllBytes();
                } catch (IOException e) {
                    log.warn("[API-REQ] 读取请求体失败: {}", e.getMessage());
                }
            }
            body = truncate(new String(cached, StandardCharsets.UTF_8));
        } else {
            body = "";
        }
        log.info("[API-REQ] {} {} clientIp={} contentType={} body={}",
                request.getMethod(), fullUrl(request), request.getRemoteAddr(), request.getContentType(),
                body.isEmpty() ? "(空)" : body);
    }

    /**
     * 输出响应日志：方法、路径、状态码、耗时、响应体。
     *
     * @param response 缓存响应包装
     * @param request  原始请求（取方法 / 路径）
     * @param costMs   处理耗时（毫秒）
     */
    private void logResponse(ContentCachingResponseWrapper response, HttpServletRequest request, long costMs) {
        String body = truncate(new String(response.getContentAsByteArray(), StandardCharsets.UTF_8));
        log.info("[API-RESP] {} {} status={} cost={}ms body={}",
                request.getMethod(), fullUrl(request), response.getStatus(), costMs,
                body.isEmpty() ? "(空)" : body);
    }

    /**
     * 判断是否 multipart 上传请求（文件上传不缓存请求体，避免占用大量内存）。
     *
     * @param request 当前请求
     * @return true 表示 multipart/form-data
     */
    private static boolean isMultipart(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType != null
                && contentType.toLowerCase(Locale.ROOT).startsWith(MediaType.MULTIPART_FORM_DATA_VALUE);
    }

    /**
     * 判断请求方法是否可能携带请求体（用于未消费请求体的补读）。
     *
     * @param request 当前请求
     * @return true 表示可能带请求体
     */
    private static boolean mayHaveBody(HttpServletRequest request) {
        String method = request.getMethod();
        return "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method);
    }

    /**
     * 拼接完整请求地址（含查询参数）。
     *
     * @param request 当前请求
     * @return 请求路径 + 查询字符串
     */
    private static String fullUrl(HttpServletRequest request) {
        String query = request.getQueryString();
        return query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
    }

    /**
     * 去除首尾空白并截断超长内容。
     *
     * @param text 原始文本
     * @return 适合控制台输出的文本
     */
    private static String truncate(String text) {
        String stripped = text.strip();
        if (stripped.length() <= MAX_BODY_LOG_LENGTH) {
            return stripped;
        }
        return stripped.substring(0, MAX_BODY_LOG_LENGTH) + "...(已截断，共 " + stripped.length() + " 字符)";
    }
}
