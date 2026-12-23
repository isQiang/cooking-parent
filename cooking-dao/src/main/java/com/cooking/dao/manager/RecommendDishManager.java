package com.cooking.dao.manager;

import com.cooking.dao.entity.RecommendDishEntity;
import com.cooking.dao.mapper.RecommendDishMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 平台推荐菜谱数据访问管理器。
 */
@Component
public class RecommendDishManager {
    private final RecommendDishMapper mapper;

    public RecommendDishManager(RecommendDishMapper mapper) {
        this.mapper = mapper;
    }

    /** 全部上架菜谱，评分降序 → 人数降序 */
    public List<RecommendDishEntity> listEnabled() {
        return mapper.listEnabled();
    }

    /** 条件筛选上架菜谱，空值 / all 表示不限 */
    public List<RecommendDishEntity> query(String keyword, String category, Integer spicy, String flavor) {
        return mapper.query(keyword, category, spicy, flavor);
    }

    /** 按 id 查菜谱（含下架状态），不存在返回 null */
    public RecommendDishEntity findById(String id) {
        return mapper.findById(id);
    }

    /** 按 id 集合批量查菜谱，空集合直接返回空列表 */
    public List<RecommendDishEntity> listByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return mapper.listByIds(ids);
    }
}