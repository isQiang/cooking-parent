package com.cooking.rating.controller;

import com.cooking.base.session.LoginSession;
import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.base.web.RepeatSubmit;
import com.cooking.common.api.ApiResponse;
import com.cooking.home.dto.DishViewDto;
import com.cooking.rating.service.RatingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评分接口（需登录），对齐小程序 services/feed.ts 的 rateDish。
 */
@RestController
@RequestMapping("/api/v1/ratings")
@RequireLogin
public class RatingController {
    @Autowired
    private RatingService ratings;

    /**
     * 给菜品打 1~5 星（重复打分覆盖旧分），返回更新后的菜品视图。
     * POST /api/v1/ratings。
     * 平台菜：评分并入展示平均分；用户自己的菜：同时写回记录评分。
     *
     * @param session 登录会话
     * @param request 请求体 { dishId, rating }
     * @return 更新后的菜品视图；404 菜品不存在
     */
    @RequirePermission("rating:create")
    @RepeatSubmit
    @PostMapping
    public ApiResponse<DishViewDto> rate(LoginSession session, @Valid @RequestBody RateRequest request) {
        return ApiResponse.ok(ratings.rate(session.userId(), request.dishId(), request.rating()));
    }

    /**
     * 评分请求体。
     *
     * @param dishId 统一菜品 id（必填）
     * @param rating 星级 1~5（必填）
     */
    public record RateRequest(@NotBlank(message = "dishId 不能为空") String dishId,
                              @NotNull(message = "评分不能为空")
                              @Min(value = 1, message = "评分为 1~5 星")
                              @Max(value = 5, message = "评分为 1~5 星") Integer rating) {
    }
}