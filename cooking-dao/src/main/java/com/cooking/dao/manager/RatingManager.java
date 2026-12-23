package com.cooking.dao.manager;

import com.cooking.dao.entity.DishRatingEntity;
import com.cooking.dao.mapper.DishRatingMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 菜品评分数据访问管理器。
 */
@Component
public class RatingManager {
    private final DishRatingMapper mapper;

    public RatingManager(DishRatingMapper mapper) {
        this.mapper = mapper;
    }

    /** 用户全部评分记录 */
    public List<DishRatingEntity> listByUser(Long userId) {
        return mapper.listByUser(userId);
    }

    /** 查用户对某菜的评分，未评分返回 null */
    public DishRatingEntity findByUserAndDish(Long userId, String dishId) {
        return mapper.findByUserAndDish(userId, dishId);
    }

    /** 评分 upsert：存在则更新，不存在则插入 */
    public int upsert(DishRatingEntity entity) {
        return mapper.upsert(entity);
    }

    /** 删除所有指向某菜的评分（记录删除时清理），返回删除行数 */
    public int deleteByDishId(String dishId) {
        return mapper.deleteByDishId(dishId);
    }
}