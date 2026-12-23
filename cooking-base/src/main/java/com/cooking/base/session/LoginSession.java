package com.cooking.base.session;

import java.io.Serializable;
import java.time.Instant;

/**
 * 当前请求的登录会话，由 AuthInterceptor 解析 JWT 后放入请求上下文，
 * Controller 通过 {@link LoginSessionArgumentResolver} 直接注入使用。
 *
 * @param userId    登录用户 id
 * @param username  用户名（微信登录用户可能为 null）
 * @param expiresAt 令牌过期时间
 */
public record LoginSession(Long userId, String username, Instant expiresAt) implements Serializable {
}