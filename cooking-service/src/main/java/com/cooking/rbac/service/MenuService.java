package com.cooking.rbac.service;

import com.cooking.common.exception.BusinessException;
import com.cooking.dao.entity.SysMenuEntity;
import com.cooking.dao.manager.SysMenuManager;
import com.cooking.dao.manager.SysRoleMenuManager;
import com.cooking.rbac.dto.MenuDto;
import com.cooking.rbac.dto.MenuSaveRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 菜单权限管理服务（管理端）：菜单 / 权限点的增删改查与树形组装。
 * 菜单通过 parentId 组织成「目录 dir → 菜单 menu → 按钮 button」树，permission 为接口鉴权标识。
 */
@Service
public class MenuService {
    /** 菜单编码格式：字母开头，可含字母、数字、冒号、下划线、中划线 */
    private static final Pattern MENU_CODE_PATTERN = Pattern.compile("^[a-zA-Z][a-zA-Z0-9:_-]{1,63}$");
    /** 权限标识格式：如 dish:create、admin:user:role */
    private static final Pattern PERMISSION_PATTERN = Pattern.compile("^[a-zA-Z][a-zA-Z0-9:_-]{0,127}$");
    /** 允许的菜单类型 */
    private static final Set<String> MENU_TYPES = Set.of("dir", "menu", "button");
    /** 菜单名称最大长度 */
    private static final int NAME_MAX = 64;
    /** 路由 / 权限标识最大长度 */
    private static final int PATH_MAX = 128;
    /** 图标最大长度 */
    private static final int ICON_MAX = 64;

    private final SysMenuManager menus;
    private final SysRoleMenuManager roleMenus;

    public MenuService(SysMenuManager menus, SysRoleMenuManager roleMenus) {
        this.menus = menus;
        this.roleMenus = roleMenus;
    }

    /**
     * 全部菜单树（含停用 / 隐藏节点，供管理端菜单管理使用）。
     *
     * @return 树形菜单列表
     */
    public List<MenuDto> tree() {
        return MenuTreeBuilder.build(menus.listAll());
    }

    /**
     * 全部菜单扁平列表（按 sort、id 升序）。
     *
     * @return 菜单列表
     */
    public List<MenuDto> flat() {
        List<MenuDto> result = new ArrayList<>();
        for (SysMenuEntity entity : menus.listAll()) result.add(toDto(entity));
        return result;
    }

    /**
     * 新增菜单 / 权限点。
     *
     * @param request 菜单信息
     * @return 新建后的菜单 DTO
     * @throws BusinessException 400 参数不合法 / 编码重复 / 父菜单不存在
     */
    public MenuDto create(MenuSaveRequest request) {
        SysMenuEntity entity = new SysMenuEntity();
        apply(entity, request, null);
        menus.insert(entity);
        return toDto(requireMenu(entity.getId()));
    }

    /**
     * 更新菜单 / 权限点（编码不可与其他菜单重复；不能把自己挂到自己的子孙下）。
     *
     * @param id      菜单 id
     * @param request 菜单信息
     * @return 更新后的菜单 DTO
     * @throws BusinessException 404 菜单不存在；400 参数不合法
     */
    public MenuDto update(Long id, MenuSaveRequest request) {
        SysMenuEntity entity = requireMenu(id);
        apply(entity, request, id);
        menus.update(entity);
        return toDto(requireMenu(id));
    }

    /**
     * 删除菜单（存在子菜单时禁止删除；同时清理角色对它的授权）。
     *
     * @param id 菜单 id
     * @throws BusinessException 404 菜单不存在；400 仍有子菜单
     */
    public void delete(Long id) {
        requireMenu(id);
        if (menus.countByParentId(id) > 0) {
            throw new BusinessException(400, "该菜单下仍有子菜单，请先删除子菜单");
        }
        roleMenus.deleteByMenuId(id);
        menus.deleteById(id);
    }

    /**
     * 把请求字段校验并写入实体（新增 / 更新共用）。
     *
     * @param entity 待写入实体
     * @param request 请求参数
     * @param selfId 更新时为当前菜单 id，新增时为 null
     */
    private void apply(SysMenuEntity entity, MenuSaveRequest request, Long selfId) {
        String type = trim(request.menuType()).toLowerCase();
        if (!MENU_TYPES.contains(type)) {
            throw new BusinessException(400, "menuType 只能为 dir / menu / button");
        }
        String code = trim(request.menuCode());
        if (!MENU_CODE_PATTERN.matcher(code).matches()) {
            throw new BusinessException(400, "菜单编码需以字母开头，仅含字母、数字、冒号、下划线、中划线（2~64 位）");
        }
        SysMenuEntity sameCode = menus.findByCode(code);
        if (sameCode != null && (selfId == null || !sameCode.getId().equals(selfId))) {
            throw new BusinessException(400, "菜单编码已存在：" + code);
        }
        String name = trim(request.menuName());
        if (name.isEmpty()) throw new BusinessException(400, "菜单名称不能为空");
        if (name.length() > NAME_MAX) throw new BusinessException(400, "菜单名称最多 " + NAME_MAX + " 个字");

        long parentId = request.parentId() == null ? 0L : request.parentId();
        if (parentId < 0) throw new BusinessException(400, "父菜单 id 不合法");
        if (selfId != null && parentId == selfId) throw new BusinessException(400, "父菜单不能是菜单自己");
        if (parentId != 0) {
            SysMenuEntity parent = menus.findById(parentId);
            if (parent == null) throw new BusinessException(400, "父菜单不存在：" + parentId);
            if (selfId != null && isDescendant(selfId, parentId)) {
                throw new BusinessException(400, "父菜单不能是自己的子菜单");
            }
        }

        String path = trim(request.path());
        if (path.length() > PATH_MAX) throw new BusinessException(400, "路由路径最多 " + PATH_MAX + " 个字符");
        String icon = trim(request.icon());
        if (icon.length() > ICON_MAX) throw new BusinessException(400, "图标最多 " + ICON_MAX + " 个字符");
        String permission = trim(request.permission());
        if (!permission.isEmpty() && !PERMISSION_PATTERN.matcher(permission).matches()) {
            throw new BusinessException(400, "权限标识格式不合法，如 dish:create");
        }

        entity.setParentId(parentId);
        entity.setMenuCode(code);
        entity.setMenuName(name);
        entity.setMenuType(type);
        entity.setPath(path);
        entity.setIcon(icon);
        entity.setPermission(permission);
        entity.setSort(request.sort() == null ? (entity.getSort() == null ? 0 : entity.getSort()) : request.sort());
        // 新增时实体可见 / 启用为 null → 默认 true；更新时未传则保留原值
        boolean currentVisible = entity.getVisible() == null || entity.getVisible();
        boolean currentEnabled = entity.getEnabled() == null || entity.getEnabled();
        entity.setVisible(request.visible() == null ? currentVisible : request.visible());
        entity.setEnabled(request.enabled() == null ? currentEnabled : request.enabled());
    }

    /**
     * 判断 candidateParentId 是否位于 selfId 的子树内（防止把父节点设成自己的后代形成环）。
     *
     * @param selfId            当前菜单 id
     * @param candidateParentId 候选父菜单 id
     * @return 是否成环
     */
    private boolean isDescendant(Long selfId, Long candidateParentId) {
        Map<Long, SysMenuEntity> map = new HashMap<>();
        for (SysMenuEntity menu : menus.listAll()) map.put(menu.getId(), menu);
        long cursor = candidateParentId;
        for (int guard = 0; cursor != 0 && guard < 200; guard++) {
            if (cursor == selfId) return true;
            SysMenuEntity node = map.get(cursor);
            if (node == null) return false;
            cursor = node.getParentId() == null ? 0 : node.getParentId();
        }
        return false;
    }

    /**
     * 校验菜单存在，不存在抛 404。
     *
     * @param id 菜单 id
     * @return 菜单实体
     */
    private SysMenuEntity requireMenu(Long id) {
        if (id == null) throw new BusinessException(400, "菜单 id 不能为空");
        SysMenuEntity entity = menus.findById(id);
        if (entity == null) throw new BusinessException(404, "菜单不存在");
        return entity;
    }

    /**
     * 实体转叶子 DTO。
     *
     * @param entity 菜单实体
     * @return 菜单 DTO（children 为空列表）
     */
    private MenuDto toDto(SysMenuEntity entity) {
        return new MenuDto(entity.getId(), entity.getParentId() == null ? 0L : entity.getParentId(),
                entity.getMenuCode(), entity.getMenuName(), entity.getMenuType(),
                nullToEmpty(entity.getPath()), nullToEmpty(entity.getIcon()), nullToEmpty(entity.getPermission()),
                entity.getSort() == null ? 0 : entity.getSort(),
                Boolean.TRUE.equals(entity.getVisible()), Boolean.TRUE.equals(entity.getEnabled()), List.of());
    }

    /**
     * null 安全去空格。
     *
     * @param value 原值
     * @return 去空格后的字符串
     */
    private static String trim(String value) {
        return value == null ? "" : value.trim();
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
