package com.cooking.recommend.service;

import com.cooking.common.constant.SpicyLabels;
import com.cooking.dao.manager.RecommendDishManager;
import com.cooking.recommend.dto.RecommendDishDto;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 推荐页服务：按关键词 / 荤素 / 辣度 / 口味筛选平台菜谱，评分降序返回。
 * 对齐小程序 services/recommend.ts 的 fetchRecommendDishes。
 */
@Service
public class RecommendService {
    private final RecommendDishManager recommendDishes;

    public RecommendService(RecommendDishManager recommendDishes) {
        this.recommendDishes = recommendDishes;
    }

    /**
     * 条件筛选推荐菜谱。
     *
     * @param keyword  菜名模糊关键词（可空）
     * @param category 荤素分类（可空 / all）
     * @param spicy    辣度：'all' / 空表示不限，否则 0~3
     * @param flavor   口味（可空 / all）
     * @return 菜谱 DTO 列表（评分降序 → 人数降序）
     */
    public List<RecommendDishDto> query(String keyword, String category, String spicy, String flavor) {
        String kw = keyword == null ? "" : keyword.trim();
        Integer spicyLevel = SpicyLabels.parseFilter(spicy);
        return recommendDishes.query(kw, category, spicyLevel, flavor).stream()
                .map(RecommendDishDto::fromOfficial)
                .toList();
    }
}