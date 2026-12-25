package com.cooking.base.web;

import com.cooking.auth.service.TokenService;
import com.cooking.base.session.LoginSession;
import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.base.session.RequireRole;
import com.cooking.base.session.SessionAttributes;
import com.cooking.common.constant.ResultCode;
import com.cooking.common.exception.BusinessException;
import com.cooking.rbac.service.PermissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.lang.annotation.Annotation;
import java.util.HashSet;

/**
 * 登录与权限拦截器：
 * 1. 解析 Authorization: Bearer &lt;jwt&gt;（校验签名、过期时间与注销黑名单），
 *    并实时加载用户生效中的角色 / 权限标识，把完整 LoginSession 放入请求上下文；
 * 2. 标注 @RequireLogin 的接口必须登录，否则返回 401；
 * 3. 标注 @RequireRole / @RequirePermission 的接口除必须登录外，还要求具备指定角色或权限之一，
 *    否则返回 403（超级管理员直接放行）；方法上的注解优先于类上的注解；
 * 4. 未标注的接口为可选登录（匿名可访问，登录后返回个性化数据）。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    /** Authorization 请求头前缀 */
    private static final String BEARER_PREFIX = "Bearer ";

    private final TokenService tokens;
    private final PermissionService permissions;

    public AuthInterceptor(TokenService tokens, PermissionService permissions) {
        this.tokens = tokens;
        this.permissions = permissions;
    }

    /**
     * 请求前置处理：解析令牌、加载权限并按注解校验登录 / 角色 / 权限。
     *
     * @param request  当前请求
     * @param response 当前响应
     * @param handler  目标处理器（非 Controller 方法直接放行）
     * @return 恒为 true（拒绝通过抛 BusinessException 实现）
     * @throws BusinessException 401 需登录但未携带有效令牌；403 已登录但缺少所需角色 / 权限
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) return true;

        RequireLogin requireLogin = findAnnotation(method, RequireLogin.class);
        RequirePermission requirePermission = findAnnotation(method, RequirePermission.class);
        RequireRole requireRole = findAnnotation(method, RequireRole.class);
        boolean required = requireLogin != null || requirePermission != null || requireRole != null;

        LoginSession session = null;
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
            LoginSession base = tokens.parse(authorization.substring(BEARER_PREFIX.length()).trim());
            if (base != null) {
                // 角色 / 权限每次实时从 RBAC 表加载（管理员调整授权后即时生效，无需重新登录）
                session = new LoginSession(base.userId(), base.username(), base.expiresAt(),
                        new HashSet<>(permissions.roleCodesOf(base.userId())),
                        new HashSet<>(permissions.permissionCodesOf(base.userId())));
            }
        }
        if (session != null) {
            request.setAttribute(SessionAttributes.LOGIN_SESSION, session);
        }
        if (required && session == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.code(), ResultCode.UNAUTHORIZED.message());
        }
        if (session == null) return true;

        if (requireRole != null && !permissions.hasAnyRole(session, requireRole.value())) {
            throw new BusinessException(ResultCode.FORBIDDEN.code(), "无权限访问：缺少所需角色");
        }
        if (requirePermission != null && !permissions.hasAnyPermission(session, requirePermission.value())) {
            throw new BusinessException(ResultCode.FORBIDDEN.code(), "无权限访问：缺少所需权限");
        }
        return true;
    }

    /**
     * 查找注解：方法上的注解优先，其次取 Controller 类上的注解。
     *
     * @param method 目标 Controller 方法
     * @param type   注解类型
     * @param <A>    注解泛型
     * @return 注解实例，未标注返回 null
     */
    private <A extends Annotation> A findAnnotation(HandlerMethod method, Class<A> type) {
        A annotation = method.getMethodAnnotation(type);
        if (annotation != null) return annotation;
        return method.getBeanType().getAnnotation(type);
    }
}
