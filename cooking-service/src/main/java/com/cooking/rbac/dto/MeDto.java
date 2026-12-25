package com.cooking.rbac.dto;

import java.util.List;

/**
 * 当前登录用户信息（GET /api/v1/auth/me）：基础资料 + 角色 + 权限标识 + 可见菜单树。
 *
 * @param userId      用户 id
 * @param username    用户名（微信登录用户可能为 null）
 * @param nickname    昵称
 * @param avatarUrl   头像 URL（空串表示文字头像）
 * @param roles       生效中的角色编码列表
 * @param permissions 生效中的权限标识列表（超级管理员返回全部启用菜单权限）
 * @param menus       当前用户可见的菜单树（仅 visible=true 的菜单/目录）
 */
public record MeDto(Long userId, String username, String nickname, String avatarUrl,
                    List<String> roles, List<String> permissions, List<MenuDto> menus) {

    /**
     * 规范化构造：列表字段 null 视为空列表。
     */
    public MeDto {
        roles = roles == null ? List.of() : List.copyOf(roles);
        permissions = permissions == null ? List.of() : List.copyOf(permissions);
        menus = menus == null ? List.of() : List.copyOf(menus);
    }
}
