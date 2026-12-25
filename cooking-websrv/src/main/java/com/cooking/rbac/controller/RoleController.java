package com.cooking.rbac.controller;

import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.base.web.RepeatSubmit;
import com.cooking.common.api.ApiResponse;
import com.cooking.rbac.dto.RoleDto;
import com.cooking.rbac.dto.RoleSaveRequest;
import com.cooking.rbac.service.RoleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理接口（管理端，需登录 + 对应权限标识）：
 * 角色增删改查、角色菜单授权查询与分配。
 * 权限标识：admin:role:list / admin:role:create / admin:role:update / admin:role:delete / admin:role:menu。
 */
@RestController
@RequestMapping("/api/v1/admin/roles")
@RequireLogin
public class RoleController {
    @Autowired
    private RoleService roles;

    /**
     * 查询全部角色（含停用，按 sort、id 升序）。
     * GET /api/v1/admin/roles。
     *
     * @return 角色列表
     */
    @RequirePermission("admin:role:list")
    @GetMapping
    public ApiResponse<List<RoleDto>> list() {
        return ApiResponse.ok(roles.list());
    }

    /**
     * 查询单个角色。
     * GET /api/v1/admin/roles/{id}。
     *
     * @param id 角色 id
     * @return 角色详情；不存在 404
     */
    @RequirePermission("admin:role:list")
    @GetMapping("/{id}")
    public ApiResponse<RoleDto> get(@PathVariable("id") Long id) {
        return ApiResponse.ok(roles.get(id));
    }

    /**
     * 新增自定义角色（builtIn=false）。
     * POST /api/v1/admin/roles。
     *
     * @param request 角色信息 { roleCode, roleName, description?, sort?, enabled? }
     * @return 新建后的角色
     */
    @RequirePermission("admin:role:create")
    @RepeatSubmit
    @PostMapping
    public ApiResponse<RoleDto> create(@RequestBody RoleSaveRequest request) {
        return ApiResponse.ok(roles.create(request));
    }

    /**
     * 更新角色（名称 / 说明 / 排序 / 启停；角色编码不可改，ROLE_SUPER_ADMIN 不可停用）。
     * PUT /api/v1/admin/roles/{id}。
     *
     * @param id      角色 id
     * @param request 角色信息 { roleName, description?, sort?, enabled? }
     * @return 更新后的角色
     */
    @RequirePermission("admin:role:update")
    @RepeatSubmit
    @PutMapping("/{id}")
    public ApiResponse<RoleDto> update(@PathVariable("id") Long id, @RequestBody RoleSaveRequest request) {
        return ApiResponse.ok(roles.update(id, request));
    }

    /**
     * 删除自定义角色（同时清理其菜单授权与用户绑定）；内置角色不可删除。
     * DELETE /api/v1/admin/roles/{id}。
     *
     * @param id 角色 id
     * @return 空响应
     */
    @RequirePermission("admin:role:delete")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        roles.delete(id);
        return ApiResponse.ok();
    }

    /**
     * 查询角色已授权的菜单 id 列表（菜单管理页勾选回显）。
     * GET /api/v1/admin/roles/{id}/menus。
     *
     * @param id 角色 id
     * @return 菜单 id 列表
     */
    @RequirePermission("admin:role:list")
    @GetMapping("/{id}/menus")
    public ApiResponse<List<Long>> menuIds(@PathVariable("id") Long id) {
        return ApiResponse.ok(roles.menuIdsOf(id));
    }

    /**
     * 重新分配角色菜单权限（整体覆盖；菜单 id 必须都存在）。
     * PUT /api/v1/admin/roles/{id}/menus。
     *
     * @param id      角色 id
     * @param request 请求体 { menuIds: [1, 2, ...] }，传空数组表示收回全部授权
     * @return 实际生效的菜单 id 列表
     */
    @RequirePermission("admin:role:menu")
    @RepeatSubmit
    @PutMapping("/{id}/menus")
    public ApiResponse<List<Long>> assignMenus(@PathVariable("id") Long id,
                                               @Valid @RequestBody AssignMenusRequest request) {
        return ApiResponse.ok(roles.assignMenus(id, request.menuIds()));
    }

    /**
     * 角色菜单授权请求体。
     *
     * @param menuIds 菜单 id 列表（不能为 null，可为空数组）
     */
    public record AssignMenusRequest(@NotNull(message = "menuIds 不能为空") List<Long> menuIds) {
    }
}
