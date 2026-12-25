package com.cooking.rbac.dto;

import java.util.List;

/**
 * 菜单 / 权限点返回对象；children 仅在树形接口中填充，扁平接口为空列表。
 *
 * @param id         菜单 id
 * @param parentId   父菜单 id，0 表示顶级
 * @param menuCode   菜单编码（唯一）
 * @param menuName   菜单名称
 * @param menuType   类型：dir 目录 / menu 菜单 / button 按钮
 * @param path       前端路由或页面路径（按钮可为空串）
 * @param icon       图标（emoji 或图标名）
 * @param permission 权限标识，如 dish:create；空串表示不参与鉴权
 * @param sort       同级排序值，越小越靠前
 * @param visible    是否在菜单中显示
 * @param enabled    是否启用（停用后其权限失效）
 * @param children   子菜单列表
 */
public record MenuDto(Long id, Long parentId, String menuCode, String menuName, String menuType,
                      String path, String icon, String permission, int sort, boolean visible,
                      boolean enabled, List<MenuDto> children) {

    /**
     * 规范化构造：children 为 null 时置为空列表。
     */
    public MenuDto {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
