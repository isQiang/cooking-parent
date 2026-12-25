package com.cooking.base.dto;

import java.util.List;

/**
 * 登录成功返回结果，与小程序登录接入约定一致（新增 roles / permissions 字段，旧客户端会忽略）。
 *
 * @param token       JWT 令牌，业务接口通过 Authorization: Bearer {token} 携带
 * @param expiresIn   令牌有效期（秒），当前固定 12 小时
 * @param userId      用户 id
 * @param username    用户名（微信登录用户可能为 null）
 * @param roles       生效中的角色编码列表，如 ["ROLE_USER"]
 * @param permissions 生效中的权限标识列表（超级管理员包含全部菜单权限），如 ["dish:list", ...]
 */
public record LoginResult(String token, long expiresIn, Long userId, String username,
                          List<String> roles, List<String> permissions) {

    /**
     * 规范化构造：null 视为空列表，并复制为不可变列表。
     */
    public LoginResult {
        roles = roles == null ? List.of() : List.copyOf(roles);
        permissions = permissions == null ? List.of() : List.copyOf(permissions);
    }
}
