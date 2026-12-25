package com.cooking.rbac.service;

import com.cooking.dao.entity.SysMenuEntity;
import com.cooking.rbac.dto.MenuDto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 菜单树构建工具：把扁平菜单列表组装成「目录 → 菜单 → 按钮」树形结构。
 * 输入列表按 sort、id 升序时，同级的兄弟顺序保持不变；找不到父节点的孤儿节点提升为顶级。
 */
final class MenuTreeBuilder {
    private MenuTreeBuilder() {
    }

    /**
     * 构建菜单树。
     *
     * @param menus 扁平菜单列表（已按 sort、id 排序）
     * @return 树形菜单列表
     */
    static List<MenuDto> build(List<SysMenuEntity> menus) {
        if (menus == null || menus.isEmpty()) return List.of();
        Map<Long, SysMenuEntity> byId = new LinkedHashMap<>();
        for (SysMenuEntity menu : menus) byId.put(menu.getId(), menu);

        Map<Long, List<SysMenuEntity>> childrenByParent = new LinkedHashMap<>();
        List<SysMenuEntity> roots = new ArrayList<>();
        for (SysMenuEntity menu : menus) {
            Long parentId = menu.getParentId() == null ? 0L : menu.getParentId();
            if (parentId == 0L || !byId.containsKey(parentId)) {
                roots.add(menu);
            } else {
                childrenByParent.computeIfAbsent(parentId, k -> new ArrayList<>()).add(menu);
            }
        }
        roots.sort(Comparator.comparing((SysMenuEntity m) -> m.getSort() == null ? 0 : m.getSort())
                .thenComparing(m -> m.getId() == null ? 0L : m.getId()));
        childrenByParent.values().forEach(list -> list.sort(
                Comparator.comparing((SysMenuEntity m) -> m.getSort() == null ? 0 : m.getSort())
                        .thenComparing(m -> m.getId() == null ? 0L : m.getId())));
        List<MenuDto> result = new ArrayList<>(roots.size());
        for (SysMenuEntity root : roots) result.add(toDto(root, childrenByParent));
        return result;
    }

    /**
     * 递归把一个节点及其子孙转成 DTO。
     *
     * @param menu            当前节点
     * @param childrenByParent 父 id → 子节点列表
     * @return 树节点 DTO
     */
    private static MenuDto toDto(SysMenuEntity menu, Map<Long, List<SysMenuEntity>> childrenByParent) {
        List<SysMenuEntity> children = childrenByParent.getOrDefault(menu.getId(), List.of());
        List<MenuDto> childDtos = new ArrayList<>(children.size());
        for (SysMenuEntity child : children) childDtos.add(toDto(child, childrenByParent));
        return new MenuDto(menu.getId(), menu.getParentId() == null ? 0L : menu.getParentId(),
                menu.getMenuCode(), menu.getMenuName(), menu.getMenuType(),
                nullToEmpty(menu.getPath()), nullToEmpty(menu.getIcon()), nullToEmpty(menu.getPermission()),
                menu.getSort() == null ? 0 : menu.getSort(),
                Boolean.TRUE.equals(menu.getVisible()), Boolean.TRUE.equals(menu.getEnabled()),
                childDtos);
    }

    /**
     * null 转空串。
     *
     * @param value 原值
     * @return 空串或原值
     */
    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
