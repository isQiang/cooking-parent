package com.cooking.base.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 安全响应头过滤器：为每个响应写入请求追踪 id 与安全头（防嗅探 / 防嵌套 / 禁缓存）。
 */
@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {
    /**
     * 写入安全响应头后放行。
     *
     * @param req   当前请求
     * @param res   当前响应
     * @param chain 过滤器链
     */
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        res.setHeader(ResponseHeaders.REQUEST_ID, UUID.randomUUID().toString());
        res.setHeader(ResponseHeaders.NO_SNIFF, "nosniff");
        res.setHeader(ResponseHeaders.FRAME_OPTIONS, "DENY");
        res.setHeader(ResponseHeaders.CACHE_CONTROL, "no-store");
        chain.doFilter(req, res);
    }
}