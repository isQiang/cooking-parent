package com.cooking.rbac.dto;

/**
 * 角色返回对象（管理端角色列表 / 用户角色详情使用）。
 *
 * @param id          角色 id
 * @param roleCode    角色编码，如 ROLE_USER（创建后不可修改）
 * @param roleName    角色名称
 * @param description 角色说明
 * @param builtIn     是否内置角色（内置角色不可删除）
 * @param enabled     是否启用（停用后该角色不再授予任何权限）
 * @param sort        排序值，越小越靠前
 * @param createdAt   创建时间（毫秒时间戳）
 */
public record RoleDto(Long id, String roleCode, String roleName, String description,
                      boolean builtIn, boolean enabled, int sort, long createdAt) {
}
