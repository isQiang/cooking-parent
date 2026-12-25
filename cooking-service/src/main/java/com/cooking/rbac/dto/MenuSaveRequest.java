package com.cooking.rbac.dto;

/**
 * 新增 / 更新菜单请求体（未传字段按默认值处理：parentId=0、空串 path/icon/permission、sort=0、visible/enabled=true）。
 *
 * @param parentId   父菜单 id，0 或 null 表示顶级
 * @param menuCode   菜单编码（必填、唯一）
 * @param menuName   菜单名称（必填）
 * @param menuType   类型：dir 目录 / menu 菜单 / button 按钮（必填）
 * @param path       前端路由或页面路径（可空）
 * @param icon       图标（可空）
 * @param permission 权限标识，如 dish:create（可空；空串表示不参与鉴权）
 * @param sort       同级排序值（可空，默认 0）
 * @param visible    是否显示（可空，默认 true）
 * @param enabled    是否启用（可空，默认 true）
 */
public record MenuSaveRequest(Long parentId, String menuCode, String menuName, String menuType,
                              String path, String icon, String permission, Integer sort,
                              Boolean visible, Boolean enabled) {
}
