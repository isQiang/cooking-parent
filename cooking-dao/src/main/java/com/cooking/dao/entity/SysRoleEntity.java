package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统角色实体，对应表 sys_role。
 * 内置角色（builtIn = true）不可删除；超级管理员编码为 ROLE_SUPER_ADMIN，代码层直接放行全部权限。
 */
@Data
public class SysRoleEntity {
    /** 角色 id */
    private Long id;
    /** 角色编码，如 ROLE_USER（唯一，创建后不可修改） */
    private String roleCode;
    /** 角色名称 */
    private String roleName;
    /** 角色说明 */
    private String description;
    /** 是否内置角色：true 内置（不可删除）/ false 自定义 */
    private Boolean builtIn;
    /** 是否启用：true 启用 / false 停用（停用后该角色不再授予任何权限） */
    private Boolean enabled;
    /** 排序值，越小越靠前 */
    private Integer sort;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 更新时间 */
    private LocalDateTime updatedAt;
}
