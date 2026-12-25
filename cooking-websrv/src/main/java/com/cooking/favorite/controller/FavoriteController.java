package com.cooking.favorite.controller;

import com.cooking.base.session.LoginSession;
import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.common.api.ApiResponse;
import com.cooking.favorite.dto.FavoriteToggleDto;
import com.cooking.favorite.service.FavoriteService;
import com.cooking.home.dto.DishViewDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 收藏接口（需登录），对齐小程序 services/feed.ts 的收藏相关函数。
 */
@RestController
@RequestMapping("/api/v1/favorites")
@RequireLogin
public class FavoriteController {
    private final FavoriteService favorites;

    public FavoriteController(FavoriteService favorites) {
        this.favorites = favorites;
    }

    /**
     * 切换收藏状态（已收藏则取消，未收藏则添加）。
     * POST /api/v1/favorites/toggle。
     *
     * @param session 登录会话
     * @param request 请求体 { dishId }
     * @return 切换后的状态 { favorited }；404 菜品不存在
     */
    @RequirePermission("favorite:toggle")
    @PostMapping("/toggle")
    public ApiResponse<FavoriteToggleDto> toggle(LoginSession session, @Valid @RequestBody ToggleRequest request) {
        return ApiResponse.ok(favorites.toggle(session.userId(), request.dishId()));
    }

    /**
     * 我的收藏列表（最新收藏在前，已删除 / 下架的菜自动跳过）。
     * GET /api/v1/favorites。
     *
     * @param session 登录会话
     * @return 菜品视图列表（RecommendDishView[] 结构）
     */
    @RequirePermission("favorite:list")
    @GetMapping
    public ApiResponse<List<DishViewDto>> list(LoginSession session) {
        return ApiResponse.ok(favorites.list(session.userId()));
    }

    /**
     * 收藏 id 列表（最新在前，「我的」页统计数量用）。
     * GET /api/v1/favorites/ids。
     *
     * @param session 登录会话
     * @return 统一菜品 id 列表
     */
    @RequirePermission("favorite:list")
    @GetMapping("/ids")
    public ApiResponse<List<String>> ids(LoginSession session) {
        return ApiResponse.ok(favorites.ids(session.userId()));
    }

    /**
     * 收藏切换请求体。
     *
     * @param dishId 统一菜品 id（必填）：官方 rec-xxx / 用户 user-{记录id}
     */
    public record ToggleRequest(@NotBlank(message = "dishId 不能为空") String dishId) {
    }
}