package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户-角色关联实体，对应表 sys_user_role（user_id + role_id 唯一）。
 */
@Data
public class SysUserRoleEntity {
    /** 关联记录 id */
    private Long id;
    /** 用户 id（users.id） */
    private Long userId;
    /** 角色 id（sys_role.id） */
    private Long roleId;
    /** 授权时间 */
    private LocalDateTime createdAt;
}
