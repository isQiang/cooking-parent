package com.cooking.base.web;

import com.cooking.auth.service.TokenService;
import com.cooking.base.session.LoginSession;
import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.SessionAttributes;
import com.cooking.common.constant.ResultCode;
import com.cooking.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录态拦截器：
 * 1. 解析 Authorization: Bearer <jwt>，合法则把 LoginSession 放入请求上下文；
 * 2. 标注 @RequireLogin 的接口必须登录，否则返回 401；
 * 3. 未标注的接口为可选登录（匿名可访问，登录后返回个性化数据）。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final TokenService tokens;

    public AuthInterceptor(TokenService tokens) {
        this.tokens = tokens;
    }

    /**
     * 请求前置处理：解析令牌并按需强制登录。
     *
     * @param request  当前请求
     * @param response 当前响应
     * @param handler  目标处理器（非 Controller 方法直接放行）
     * @return 恒为 true（拒绝通过抛 BusinessException 实现）
     * @throws BusinessException 401 需登录但未携带有效令牌
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) return true;

        boolean required = method.hasMethodAnnotation(RequireLogin.class)
                || method.getBeanType().isAnnotationPresent(RequireLogin.class);

        LoginSession session = null;
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            session = tokens.parse(authorization.substring(7).trim());
        }
        if (session != null) {
            request.setAttribute(SessionAttributes.LOGIN_SESSION, session);
        }
        if (required && session == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.code(), ResultCode.UNAUTHORIZED.message());
        }
        return true;
    }
}