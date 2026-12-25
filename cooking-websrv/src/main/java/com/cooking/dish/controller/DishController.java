package com.cooking.dish.controller;

import com.cooking.base.session.LoginSession;
import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.base.web.RepeatSubmit;
import com.cooking.common.api.ApiResponse;
import com.cooking.dish.dto.DishRecordDto;
import com.cooking.dish.dto.DishSaveRequest;
import com.cooking.dish.service.DishService;
import com.cooking.home.dto.DishViewDto;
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
 * 做菜记录接口（需登录），对齐小程序 services/dish.ts。
 * 编辑仅允许「仅自己可见 且 不是拿手好菜」的记录（否则 403）；记录不存在返回 404。
 */
@RestController
@RequestMapping("/api/v1/dishes")
@RequireLogin
public class DishController {
    @Autowired
    private DishService dishes;

    /**
     * 我的全部记录（创建时间倒序）。
     * GET /api/v1/dishes。
     *
     * @param session 登录会话
     * @return 记录列表（DishRecord[] 结构）
     */
    @RequirePermission("dish:list")
    @GetMapping
    public ApiResponse<List<DishRecordDto>> list(LoginSession session) {
        return ApiResponse.ok(dishes.list(session.userId()));
    }

    /**
     * 记一道菜（新增记录，默认仅自己可见）。
     * POST /api/v1/dishes。
     *
     * @param session 登录会话
     * @param request 记录内容（NewDishInput 结构）
     * @return 完整记录（含服务端生成的 id 与创建时间）
     */
    @RequirePermission("dish:create")
    @RepeatSubmit
    @PostMapping
    public ApiResponse<DishRecordDto> create(LoginSession session, @Valid @RequestBody DishSaveRequest request) {
        return ApiResponse.ok(dishes.create(session.userId(), request));
    }

    /**
     * 拿手好菜列表（视图模型，含收藏 / 我的评分，最多 3 道）。
     * GET /api/v1/dishes/specialties。
     *
     * @param session 登录会话
     * @return 菜品视图列表（创建时间倒序）
     */
    @RequirePermission("dish:list")
    @GetMapping("/specialties")
    public ApiResponse<List<DishViewDto>> specialties(LoginSession session) {
        return ApiResponse.ok(dishes.specialties(session.userId()));
    }

    /**
     * 编辑记录（仅自己可见且非拿手好菜才可编辑）。
     * PUT /api/v1/dishes/{id}。
     *
     * @param session 登录会话
     * @param id      记录 id
     * @param request 新的记录内容
     * @return 更新后的记录；404 记录不存在；403 当前状态不允许编辑
     */
    @RequirePermission("dish:update")
    @RepeatSubmit
    @PutMapping("/{id}")
    public ApiResponse<DishRecordDto> update(LoginSession session, @PathVariable("id") Long id,
                                             @Valid @RequestBody DishSaveRequest request) {
        return ApiResponse.ok(dishes.update(session.userId(), id, request));
    }

    /**
     * 删除记录（同时清理指向它的收藏 / 评分，不可恢复）。
     * DELETE /api/v1/dishes/{id}。
     *
     * @param session 登录会话
     * @param id      记录 id
     * @return 空响应；404 记录不存在
     */
    @RequirePermission("dish:delete")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(LoginSession session, @PathVariable("id") Long id) {
        dishes.delete(session.userId(), id);
        return ApiResponse.ok();
    }

    /**
     * 展示到首页开关（开启后进入首页列表并计入等级发布数量）。
     * PUT /api/v1/dishes/{id}/public。
     *
     * @param session 登录会话
     * @param id      记录 id
     * @param request 开关状态 { isPublic }
     * @return 更新后的记录；404 记录不存在
     */
    @RequirePermission("dish:public")
    @PutMapping("/{id}/public")
    public ApiResponse<DishRecordDto> setPublic(LoginSession session, @PathVariable("id") Long id,
                                                @Valid @RequestBody PublicRequest request) {
        return ApiResponse.ok(dishes.setPublic(session.userId(), id, request.isPublic()));
    }

    /**
     * 拿手好菜开关（最多 3 道，上限读 app_configs.specialty_limit）。
     * PUT /api/v1/dishes/{id}/specialty。
     *
     * @param session 登录会话
     * @param id      记录 id
     * @param request 开关状态 { isSpecialty }
     * @return 更新后的记录；404 记录不存在；400 已达上限（提示联系管理员扩容）
     */
    @RequirePermission("dish:specialty")
    @PutMapping("/{id}/specialty")
    public ApiResponse<DishRecordDto> setSpecialty(LoginSession session, @PathVariable("id") Long id,
                                                   @Valid @RequestBody SpecialtyRequest request) {
        return ApiResponse.ok(dishes.setSpecialty(session.userId(), id, request.isSpecialty()));
    }

    /**
     * 展示到首页开关请求体。
     *
     * @param isPublic 是否展示到首页（必填）
     */
    public record PublicRequest(@NotNull(message = "isPublic 不能为空") Boolean isPublic) {
    }

    /**
     * 拿手好菜开关请求体。
     *
     * @param isSpecialty 是否设为拿手好菜（必填）
     */
    public record SpecialtyRequest(@NotNull(message = "isSpecialty 不能为空") Boolean isSpecialty) {
    }
}