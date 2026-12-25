package com.cooking.base.session;

import java.io.Serializable;
import java.time.Instant;
import java.util.Set;

/**
 * 当前请求的登录会话，由 AuthInterceptor 解析 JWT 并从 RBAC 表加载角色 / 权限后放入请求上下文，
 * Controller 通过 {@link LoginSessionArgumentResolver} 直接注入使用。
 *
 * @param userId      登录用户 id
 * @param username    用户名（微信登录用户可能为 null）
 * @param expiresAt   令牌过期时间
 * @param roles       生效中的角色编码集合（来自 sys_role，已过滤停用角色）
 * @param permissions 生效中的权限标识集合（来自 sys_menu.permission，已过滤停用菜单）
 */
public record LoginSession(Long userId, String username, Instant expiresAt,
                           Set<String> roles, Set<String> permissions) implements Serializable {

    /**
     * 规范化构造：null 视为空集合，并复制为不可变集合。
     */
    public LoginSession {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
    }

    /**
     * 仅包含令牌基础信息的会话（无角色 / 权限，供不查库的场景使用）。
     *
     * @param userId    登录用户 id
     * @param username  用户名
     * @param expiresAt 令牌过期时间
     */
    public LoginSession(Long userId, String username, Instant expiresAt) {
        this(userId, username, expiresAt, Set.of(), Set.of());
    }

    /**
     * 是否拥有指定角色编码。
     *
     * @param roleCode 角色编码，如 ROLE_SUPER_ADMIN
     * @return 是否拥有
     */
    public boolean hasRole(String roleCode) {
        return roles.contains(roleCode);
    }

    /**
     * 是否拥有指定权限标识（超级管理员直接判定为拥有）。
     *
     * @param permission 权限标识，如 dish:create
     * @return 是否拥有
     */
    public boolean hasPermission(String permission) {
        return roles.contains("ROLE_SUPER_ADMIN") || permissions.contains(permission);
    }
}
