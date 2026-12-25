package com.cooking.rbac.controller;

import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.base.web.RepeatSubmit;
import com.cooking.common.api.ApiResponse;
import com.cooking.rbac.dto.MenuDto;
import com.cooking.rbac.dto.MenuSaveRequest;
import com.cooking.rbac.service.MenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 菜单权限管理接口（管理端，需登录 + 对应权限标识）：
 * 菜单 / 权限点（目录 dir、菜单 menu、按钮 button）的增删改查，树形或扁平返回。
 * 权限标识：admin:menu:list / admin:menu:create / admin:menu:update / admin:menu:delete。
 */
@RestController
@RequestMapping("/api/v1/admin/menus")
@RequireLogin
public class MenuController {
    @Autowired
    private MenuService menus;

    /**
     * 查询菜单列表：默认返回树形结构（含停用 / 隐藏节点），flat=true 时返回扁平列表。
     * GET /api/v1/admin/menus。
     *
     * @param flat 是否扁平返回（默认 false 树形）
     * @return 菜单列表
     */
    @RequirePermission("admin:menu:list")
    @GetMapping
    public ApiResponse<List<MenuDto>> list(@RequestParam(value = "flat", defaultValue = "false") boolean flat) {
        return ApiResponse.ok(flat ? menus.flat() : menus.tree());
    }

    /**
     * 新增菜单 / 权限点。
     * POST /api/v1/admin/menus。
     *
     * @param request 菜单信息 { parentId?, menuCode, menuName, menuType, path?, icon?, permission?, sort?, visible?, enabled? }
     * @return 新建后的菜单
     */
    @RequirePermission("admin:menu:create")
    @RepeatSubmit
    @PostMapping
    public ApiResponse<MenuDto> create(@RequestBody MenuSaveRequest request) {
        return ApiResponse.ok(menus.create(request));
    }

    /**
     * 更新菜单 / 权限点（不能把自己挂到自己的子孙下）。
     * PUT /api/v1/admin/menus/{id}。
     *
     * @param id      菜单 id
     * @param request 菜单信息
     * @return 更新后的菜单
     */
    @RequirePermission("admin:menu:update")
    @RepeatSubmit
    @PutMapping("/{id}")
    public ApiResponse<MenuDto> update(@PathVariable("id") Long id, @RequestBody MenuSaveRequest request) {
        return ApiResponse.ok(menus.update(id, request));
    }

    /**
     * 删除菜单 / 权限点（存在子菜单时拒绝；同时清理角色授权）。
     * DELETE /api/v1/admin/menus/{id}。
     *
     * @param id 菜单 id
     * @return 空响应
     */
    @RequirePermission("admin:menu:delete")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        menus.delete(id);
        return ApiResponse.ok();
    }
}
