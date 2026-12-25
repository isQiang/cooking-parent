package com.cooking.rbac.service;

import com.cooking.common.exception.BusinessException;
import com.cooking.common.util.TimeUtils;
import com.cooking.dao.entity.SysMenuEntity;
import com.cooking.dao.entity.SysRoleEntity;
import com.cooking.dao.manager.SysMenuManager;
import com.cooking.dao.manager.SysRoleManager;
import com.cooking.dao.manager.SysRoleMenuManager;
import com.cooking.dao.manager.SysUserRoleManager;
import com.cooking.rbac.dto.RoleDto;
import com.cooking.rbac.dto.RoleSaveRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 角色管理服务（管理端）：角色的增删改查 + 给角色分配菜单权限。
 * 内置角色不可删除；ROLE_SUPER_ADMIN 不可停用；角色编码创建后不可修改。
 */
@Service
public class RoleService {
    /** 角色编码格式：大写字母开头，仅含大写字母、数字、下划线（如 ROLE_EDITOR） */
    private static final Pattern ROLE_CODE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]{1,63}$");
    /** 角色名称最大长度 */
    private static final int NAME_MAX = 64;
    /** 角色说明最大长度 */
    private static final int DESC_MAX = 255;

    private final SysRoleManager roles;
    private final SysRoleMenuManager roleMenus;
    private final SysMenuManager menus;
    private final SysUserRoleManager userRoles;

    public RoleService(SysRoleManager roles, SysRoleMenuManager roleMenus, SysMenuManager menus,
                       SysUserRoleManager userRoles) {
        this.roles = roles;
        this.roleMenus = roleMenus;
        this.menus = menus;
        this.userRoles = userRoles;
    }

    /**
     * 查询全部角色（含停用，按 sort、id 升序）。
     *
     * @return 角色列表
     */
    public List<RoleDto> list() {
        List<RoleDto> result = new ArrayList<>();
        for (SysRoleEntity role : roles.listAll()) result.add(toDto(role));
        return result;
    }

    /**
     * 查询单个角色。
     *
     * @param id 角色 id
     * @return 角色 DTO
     * @throws BusinessException 404 角色不存在
     */
    public RoleDto get(Long id) {
        return toDto(requireRole(id));
    }

    /**
     * 新增自定义角色（builtIn 固定为 false）。
     *
     * @param request 角色信息（roleCode 必填且符合大写编码格式）
     * @return 新建后的角色 DTO
     * @throws BusinessException 400 编码格式不合法 / 编码已存在 / 名称为空
     */
    public RoleDto create(RoleSaveRequest request) {
        String code = trim(request.roleCode());
        if (!ROLE_CODE_PATTERN.matcher(code).matches()) {
            throw new BusinessException(400, "角色编码需以大写字母开头，仅含大写字母、数字、下划线（如 ROLE_EDITOR）");
        }
        if (roles.findByCode(code) != null) {
            throw new BusinessException(400, "角色编码已存在：" + code);
        }
        SysRoleEntity entity = new SysRoleEntity();
        entity.setRoleCode(code);
        entity.setRoleName(requireName(request.roleName()));
        entity.setDescription(normalizeDescription(request.description()));
        entity.setBuiltIn(false);
        entity.setEnabled(request.enabled() == null || request.enabled());
        entity.setSort(request.sort() == null ? 0 : request.sort());
        roles.insert(entity);
        return toDto(requireRole(entity.getId()));
    }

    /**
     * 更新角色（角色编码不可改；ROLE_SUPER_ADMIN 不可停用）。
     *
     * @param id      角色 id
     * @param request 角色信息（roleCode 字段忽略）
     * @return 更新后的角色 DTO
     * @throws BusinessException 404 角色不存在；400 参数不合法
     */
    public RoleDto update(Long id, RoleSaveRequest request) {
        SysRoleEntity entity = requireRole(id);
        String name = requireName(request.roleName());
        boolean enabled = request.enabled() == null ? Boolean.TRUE.equals(entity.getEnabled()) : request.enabled();
        if (!enabled && PermissionService.ROLE_SUPER_ADMIN.equals(entity.getRoleCode())) {
            throw new BusinessException(400, "内置超级管理员角色不可停用");
        }
        entity.setRoleName(name);
        entity.setDescription(normalizeDescription(request.description()));
        entity.setSort(request.sort() == null ? (entity.getSort() == null ? 0 : entity.getSort()) : request.sort());
        entity.setEnabled(enabled);
        roles.update(entity);
        return toDto(requireRole(id));
    }

    /**
     * 删除自定义角色（同时清理其菜单授权与用户绑定）；内置角色不可删除。
     *
     * @param id 角色 id
     * @throws BusinessException 404 角色不存在；400 内置角色不可删除
     */
    public void delete(Long id) {
        SysRoleEntity entity = requireRole(id);
        if (Boolean.TRUE.equals(entity.getBuiltIn())) {
            throw new BusinessException(400, "内置角色不可删除，可停用或调整菜单授权");
        }
        roleMenus.deleteByRoleId(id);
        userRoles.deleteByRoleId(id);
        roles.deleteById(id);
    }

    /**
     * 查询角色已授权的菜单 id 列表（用于前端勾选菜单树）。
     *
     * @param roleId 角色 id
     * @return 菜单 id 列表
     * @throws BusinessException 404 角色不存在
     */
    public List<Long> menuIdsOf(Long roleId) {
        requireRole(roleId);
        return roleMenus.listMenuIdsByRoleId(roleId);
    }

    /**
     * 重新分配角色的菜单权限：先清空旧授权再逐个写入（校验菜单 id 必须都存在）。
     *
     * @param roleId  角色 id
     * @param menuIds 菜单 id 列表（可为空，表示收回全部授权）
     * @return 实际生效的菜单 id 列表
     * @throws BusinessException 404 角色不存在；400 存在无效菜单 id
     */
    public List<Long> assignMenus(Long roleId, List<Long> menuIds) {
        requireRole(roleId);
        List<Long> wanted = menuIds == null ? List.of()
                : menuIds.stream().filter(Objects::nonNull).distinct().toList();
        Set<Long> validIds = new HashSet<>();
        for (SysMenuEntity menu : menus.listAll()) validIds.add(menu.getId());
        for (Long menuId : wanted) {
            if (!validIds.contains(menuId)) {
                throw new BusinessException(400, "存在无效的菜单 id：" + menuId);
            }
        }
        roleMenus.deleteByRoleId(roleId);
        for (Long menuId : wanted) roleMenus.insert(roleId, menuId);
        return wanted;
    }

    /**
     * 校验角色存在，不存在抛 404。
     *
     * @param id 角色 id
     * @return 角色实体
     */
    private SysRoleEntity requireRole(Long id) {
        if (id == null) throw new BusinessException(400, "角色 id 不能为空");
        SysRoleEntity entity = roles.findById(id);
        if (entity == null) throw new BusinessException(404, "角色不存在");
        return entity;
    }

    /**
     * 校验并规范化角色名称。
     *
     * @param raw 原始输入
     * @return 去空格后的名称
     */
    private String requireName(String raw) {
        String name = trim(raw);
        if (name.isEmpty()) throw new BusinessException(400, "角色名称不能为空");
        if (name.length() > NAME_MAX) throw new BusinessException(400, "角色名称最多 " + NAME_MAX + " 个字");
        return name;
    }

    /**
     * 规范化角色说明（可空，超长截断）。
     *
     * @param raw 原始输入
     * @return 说明文本
     */
    private String normalizeDescription(String raw) {
        String text = trim(raw);
        return text.length() > DESC_MAX ? text.substring(0, DESC_MAX) : text;
    }

    /**
     * 实体转 DTO。
     *
     * @param entity 角色实体
     * @return 角色 DTO
     */
    private RoleDto toDto(SysRoleEntity entity) {
        return new RoleDto(entity.getId(), entity.getRoleCode(), entity.getRoleName(),
                entity.getDescription() == null ? "" : entity.getDescription(),
                Boolean.TRUE.equals(entity.getBuiltIn()), Boolean.TRUE.equals(entity.getEnabled()),
                entity.getSort() == null ? 0 : entity.getSort(), TimeUtils.toMillis(entity.getCreatedAt()));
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
}
