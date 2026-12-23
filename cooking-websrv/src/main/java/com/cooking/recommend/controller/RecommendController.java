package com.cooking.recommend.controller;

import com.cooking.common.api.ApiResponse;
import com.cooking.recommend.dto.RecommendDishDto;
import com.cooking.recommend.service.RecommendService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 推荐页接口（无需登录），对齐小程序 services/recommend.ts 的 fetchRecommendDishes。
 */
@RestController
@RequestMapping("/api/v1/recommend")
public class RecommendController {
    private final RecommendService recommend;

    public RecommendController(RecommendService recommend) {
        this.recommend = recommend;
    }

    /**
     * 推荐菜谱筛选查询。
     * GET /api/v1/recommend/dishes。
     * sort 目前固定 rating_desc（评分降序 → 人数降序），参数保留以兼容前端约定。
     *
     * @param keyword  菜名模糊关键词（可空）
     * @param category 荤素筛选：meat / veg / egg / other / all（可空）
     * @param spicy    辣度筛选：0~3 / all（可空）
     * @param flavor   口味筛选：home / sweet_sour / sour_spicy / mala / garlic / light / sauce / all（可空）
     * @param sort     排序方式，当前仅支持 rating_desc
     * @return 菜谱列表（RecommendDish[] 结构，评分降序）
     */
    @GetMapping("/dishes")
    public ApiResponse<List<RecommendDishDto>> dishes(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String spicy,
            @RequestParam(required = false) String flavor,
            @RequestParam(required = false, defaultValue = "rating_desc") String sort) {
        return ApiResponse.ok(recommend.query(keyword, category, spicy, flavor));
    }
}