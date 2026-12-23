package com.cooking.dao.mapper;

import com.cooking.dao.entity.DishFavoriteEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 菜品收藏表 Mapper，SQL 见 resources/mapper/DishFavoriteMapper.xml。
 */
@Mapper
public interface DishFavoriteMapper {
    /**
     * 用户收藏列表，最新收藏在前（created_at DESC, id DESC）。
     *
     * @param userId 用户 id
     * @return 收藏记录列表
     */
    List<DishFavoriteEntity> listByUser(@Param("userId") Long userId);

    /**
     * 查用户对某菜的收藏记录（判断是否已收藏）。
     *
     * @param userId 用户 id
     * @param dishId 统一菜品 id
     * @return 收藏记录，未收藏返回 null
     */
    DishFavoriteEntity findByUserAndDish(@Param("userId") Long userId, @Param("dishId") String dishId);

    /**
     * 新增收藏，回填自增 id。
     *
     * @param entity 收藏实体
     * @return 影响行数
     */
    int insert(DishFavoriteEntity entity);

    /**
     * 取消收藏。
     *
     * @param userId 用户 id
     * @param dishId 统一菜品 id
     * @return 影响行数
     */
    int deleteByUserAndDish(@Param("userId") Long userId, @Param("dishId") String dishId);

    /**
     * 统计用户收藏数量。
     *
     * @param userId 用户 id
     * @return 收藏数量
     */
    int countByUser(@Param("userId") Long userId);

    /**
     * 只保留最新的 keep 条收藏，淘汰更旧的（收藏达到上限时调用）。
     *
     * @param userId 用户 id
     * @param keep   保留条数
     * @return 删除行数
     */
    int deleteOldestBeyond(@Param("userId") Long userId, @Param("keep") int keep);

    /**
     * 删除所有指向某菜的收藏（做菜记录被删除时清理）。
     *
     * @param dishId 统一菜品 id
     * @return 删除行数
     */
    int deleteByDishId(@Param("dishId") String dishId);
}