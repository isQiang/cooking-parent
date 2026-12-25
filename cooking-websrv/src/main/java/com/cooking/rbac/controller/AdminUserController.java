package com.cooking.rbac.controller;

import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.base.web.RepeatSubmit;
import com.cooking.common.api.ApiResponse;
import com.cooking.rbac.dto.AdminUserDto;
import com.cooking.rbac.dto.PageDto;
import com.cooking.rbac.service.UserRoleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户角色管理接口（管理端，需登录 + 对应权限标识）：
 * 分页查询用户及其角色、查询 / 重新分配用户角色。
 * 权限标识：admin:user:list（查看用户与角色）/ admin:user:role（分配角色）。
 */
@RestController
@RequestMapping("/api/v1/admin/users")
@RequireLogin
public class AdminUserController {
    @Autowired
    private UserRoleService userRoles;

    /**
     * 分页查询用户列表（附带每个用户已绑定的角色 id 与角色编码）。
     * GET /api/v1/admin/users?page=1&pageSize=20&keyword=。
     *
     * @param page     页码（从 1 开始，默认 1）
     * @param pageSize 每页数量（默认 20，最大 100）
     * @param keyword  关键词，匹配用户名 / 昵称 / 手机号（可空）
     * @return 分页用户列表
     */
    @RequirePermission("admin:user:list")
    @GetMapping
    public ApiResponse<PageDto<AdminUserDto>> page(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize,
            @RequestParam(value = "keyword", defaultValue = "") String keyword) {
        return ApiResponse.ok(userRoles.page(page, pageSize, keyword));
    }

    /**
     * 查询某用户已绑定的角色 id 列表（分配角色页回显）。
     * GET /api/v1/admin/users/{id}/roles。
     *
     * @param id 用户 id
     * @return 角色 id 列表
     */
    @RequirePermission("admin:user:list")
    @GetMapping("/{id}/roles")
    public ApiResponse<List<Long>> roleIds(@PathVariable("id") Long id) {
        return ApiResponse.ok(userRoles.roleIdsOfUser(id));
    }

    /**
     * 重新分配用户角色（整体覆盖）：至少保留一个角色；系统至少保留一个超级管理员。
     * PUT /api/v1/admin/users/{id}/roles。
     *
     * @param id      用户 id
     * @param request 请求体 { roleIds: [1, 3] }
     * @return 更新后的用户信息（含最新角色）
     */
    @RequirePermission("admin:user:role")
    @RepeatSubmit
    @PutMapping("/{id}/roles")
    public ApiResponse<AdminUserDto> assignRoles(@PathVariable("id") Long id,
                                                 @Valid @RequestBody AssignRolesRequest request) {
        return ApiResponse.ok(userRoles.assignRoles(id, request.roleIds()));
    }

    /**
     * 用户角色分配请求体。
     *
     * @param roleIds 角色 id 列表（不能为 null，且至少一个）
     */
    public record AssignRolesRequest(@NotNull(message = "roleIds 不能为空") List<Long> roleIds) {
    }
}
