package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色-菜单关联实体，对应表 sys_role_menu（role_id + menu_id 唯一）。
 */
@Data
public class SysRoleMenuEntity {
    /** 关联记录 id */
    private Long id;
    /** 角色 id（sys_role.id） */
    private Long roleId;
    /** 菜单 id（sys_menu.id） */
    private Long menuId;
    /** 授权时间 */
    private LocalDateTime createdAt;
}
