package com.cooking.rbac.dto;

/**
 * 新增 / 更新角色请求体。
 *
 * @param roleCode    角色编码（仅新增时生效，格式如 ROLE_EDITOR；更新时忽略）
 * @param roleName    角色名称（必填）
 * @param description 角色说明（可空）
 * @param sort        排序值，越小越靠前（可空，默认 0）
 * @param enabled     是否启用（可空，默认 true）
 */
public record RoleSaveRequest(String roleCode, String roleName, String description, Integer sort, Boolean enabled) {
}
