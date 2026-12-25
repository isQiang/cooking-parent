package com.cooking.rbac.dto;

import java.util.List;

/**
 * 管理端用户列表项：基础资料 + 已绑定角色。
 *
 * @param id        用户 id
 * @param phone     手机号（未绑定为 null）
 * @param username  用户名（未设置为 null）
 * @param nickname  昵称
 * @param avatarUrl 头像 URL（空串表示文字头像）
 * @param bio       个性签名
 * @param roleIds   已绑定角色 id 列表
 * @param roleCodes 已绑定角色编码列表
 * @param createdAt 注册时间（毫秒时间戳）
 */
public record AdminUserDto(Long id, String phone, String username, String nickname, String avatarUrl,
                           String bio, List<Long> roleIds, List<String> roleCodes, long createdAt) {

    /**
     * 规范化构造：列表字段 null 视为空列表。
     */
    public AdminUserDto {
        roleIds = roleIds == null ? List.of() : List.copyOf(roleIds);
        roleCodes = roleCodes == null ? List.of() : List.copyOf(roleCodes);
    }
}
