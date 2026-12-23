package com.cooking.dao.mapper;

import com.cooking.dao.entity.DishRatingEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 菜品评分表 Mapper，SQL 见 resources/mapper/DishRatingMapper.xml。
 */
@Mapper
public interface DishRatingMapper {
    /**
     * 用户全部评分记录（组装「我的评分」映射用）。
     *
     * @param userId 用户 id
     * @return 评分记录列表
     */
    List<DishRatingEntity> listByUser(@Param("userId") Long userId);

    /**
     * 查用户对某菜的评分。
     *
     * @param userId 用户 id
     * @param dishId 统一菜品 id
     * @return 评分记录，未评分返回 null
     */
    DishRatingEntity findByUserAndDish(@Param("userId") Long userId, @Param("dishId") String dishId);

    /**
     * 评分 upsert：已存在则更新星级，不存在则插入。
     *
     * @param entity 评分实体
     * @return 影响行数
     */
    int upsert(DishRatingEntity entity);

    /**
     * 删除所有指向某菜的评分（做菜记录被删除时清理）。
     *
     * @param dishId 统一菜品 id
     * @return 删除行数
     */
    int deleteByDishId(@Param("dishId") String dishId);
}