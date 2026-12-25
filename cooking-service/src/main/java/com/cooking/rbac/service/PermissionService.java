package com.cooking.rbac.service;

import com.cooking.base.session.LoginSession;
import com.cooking.dao.entity.SysMenuEntity;
import com.cooking.dao.entity.SysRoleEntity;
import com.cooking.dao.manager.SysMenuManager;
import com.cooking.dao.manager.SysRoleManager;
import com.cooking.dao.manager.SysUserRoleManager;
import com.cooking.rbac.dto.MenuDto;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 权限查询服务（RBAC 读侧）：
 * 用户 → 启用角色 → 角色授权菜单 → 菜单权限标识，是 {@code @RequirePermission} / {@code @RequireRole} 的判定依据。
 * <p>
 * 规则：
 * <ul>
 *   <li>只有启用中的角色（sys_role.status=1）参与授权；</li>
 *   <li>只有启用中的菜单（sys_menu.status=1）的 permission 生效；</li>
 *   <li>角色编码为 ROLE_SUPER_ADMIN 的超级管理员直接拥有全部权限（不看 role_menu）；</li>
 *   <li>新用户（无任何角色记录）在登录 / 注册时自动补默认角色 ROLE_USER。</li>
 * </ul>
 */
@Service
public class PermissionService {
    /** 超级管理员角色编码：代码层直接放行全部权限与角色校验 */
    public static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";
    /** 默认角色编码：新注册 / 首次登录且无任何角色的用户自动授予 */
    public static final String ROLE_USER = "ROLE_USER";

    private final SysRoleManager roles;
    private final SysMenuManager menus;
    private final SysUserRoleManager userRoles;

    public PermissionService(SysRoleManager roles, SysMenuManager menus, SysUserRoleManager userRoles) {
        this.roles = roles;
        this.menus = menus;
        this.userRoles = userRoles;
    }

    /**
     * 查询用户生效中的角色编码列表（只含启用角色，按 sort 升序）。
     *
     * @param userId 用户 id
     * @return 角色编码列表，无角色返回空列表
     */
    public List<String> roleCodesOf(Long userId) {
        if (userId == null) return List.of();
        List<String> result = new ArrayList<>();
        for (SysRoleEntity role : roles.listByUserId(userId)) {
            result.add(role.getRoleCode());
        }
        return result;
    }

    /**
     * 查询用户生效中的权限标识列表（由启用角色的启用菜单 permission 去重得到，顺序稳定）。
     *
     * @param userId 用户 id
     * @return 权限标识列表，无权限返回空列表
     */
    public List<String> permissionCodesOf(Long userId) {
        if (userId == null) return List.of();
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (SysMenuEntity menu : menus.listByUserId(userId)) {
            String permission = menu.getPermission();
            if (permission != null && !permission.isBlank()) set.add(permission.trim());
        }
        return List.copyOf(set);
    }

    /**
     * 当前用户可见的菜单树（只包含已授权、启用且 visible=true 的菜单 / 目录，按钮节点也会保留用于权限判定展示）。
     *
     * @param userId 用户 id
     * @return 树形菜单列表
     */
    public List<MenuDto> menuTreeOf(Long userId) {
        if (userId == null) return List.of();
        List<SysMenuEntity> visible = menus.listByUserId(userId).stream()
                .filter(menu -> Boolean.TRUE.equals(menu.getVisible()))
                .toList();
        return MenuTreeBuilder.build(visible);
    }

    /**
     * 判断会话是否满足任一角色（超级管理员直接放行）。
     *
     * @param session 登录会话
     * @param required 需要的角色编码（任一满足即可）
     * @return 是否通过
     */
    public boolean hasAnyRole(LoginSession session, String... required) {
        if (session == null) return false;
        if (session.roles().contains(ROLE_SUPER_ADMIN)) return true;
        if (required == null) return false;
        for (String role : required) {
            if (role != null && !role.isBlank() && session.roles().contains(role.trim())) return true;
        }
        return false;
    }

    /**
     * 判断会话是否满足任一权限标识（超级管理员直接放行）。
     *
     * @param session  登录会话
     * @param required 需要的权限标识（任一满足即可）
     * @return 是否通过
     */
    public boolean hasAnyPermission(LoginSession session, String... required) {
        if (session == null) return false;
        if (session.roles().contains(ROLE_SUPER_ADMIN)) return true;
        if (required == null || required.length == 0) return true;
        for (String permission : required) {
            if (permission != null && !permission.isBlank() && session.permissions().contains(permission.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 确保用户至少拥有一个角色：若 sys_user_role 中无任何记录，则补授默认角色 ROLE_USER。
     * 在登录 / 注册成功时调用，兼容历史数据与删除全部角色后的兜底。
     *
     * @param userId 用户 id
     */
    public void ensureDefaultRole(Long userId) {
        if (userId == null) return;
        if (userRoles.countByUserId(userId) > 0) return;
        SysRoleEntity defaultRole = roles.findByCode(ROLE_USER);
        if (defaultRole != null) userRoles.insert(userId, defaultRole.getId());
    }
}
