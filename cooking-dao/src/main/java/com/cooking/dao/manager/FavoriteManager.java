package com.cooking.dao.manager;

import com.cooking.dao.entity.DishFavoriteEntity;
import com.cooking.dao.mapper.DishFavoriteMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 菜品收藏数据访问管理器。
 */
@Component
public class FavoriteManager {
    private final DishFavoriteMapper mapper;

    public FavoriteManager(DishFavoriteMapper mapper) {
        this.mapper = mapper;
    }

    /** 用户收藏列表，最新收藏在前 */
    public List<DishFavoriteEntity> listByUser(Long userId) {
        return mapper.listByUser(userId);
    }

    /** 查用户对某菜的收藏记录，未收藏返回 null */
    public DishFavoriteEntity findByUserAndDish(Long userId, String dishId) {
        return mapper.findByUserAndDish(userId, dishId);
    }

    /** 新增收藏并回填自增 id，返回影响行数 */
    public int insert(DishFavoriteEntity entity) {
        return mapper.insert(entity);
    }

    /** 取消收藏，返回影响行数 */
    public int deleteByUserAndDish(Long userId, String dishId) {
        return mapper.deleteByUserAndDish(userId, dishId);
    }

    /** 统计用户收藏数量 */
    public int countByUser(Long userId) {
        return mapper.countByUser(userId);
    }

    /** 只保留最新的 keep 条收藏，返回删除行数 */
    public int deleteOldestBeyond(Long userId, int keep) {
        return mapper.deleteOldestBeyond(userId, keep);
    }

    /** 删除所有指向某菜的收藏（记录删除时清理），返回删除行数 */
    public int deleteByDishId(String dishId) {
        return mapper.deleteByDishId(dishId);
    }
}