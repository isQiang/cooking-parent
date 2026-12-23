package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜品收藏实体，对应表 dish_favorites。
 * 同一用户对同一菜品只有一条记录（唯一键 user_id + dish_id）。
 */
@Data
public class DishFavoriteEntity {
    /** 收藏记录 id（自增主键） */
    private Long id;
    /** 收藏用户 id */
    private Long userId;
    /** 统一菜品 id：官方 rec-xxx / 用户 user-{记录id} */
    private String dishId;
    /** 收藏时间（列表按它倒序，最新收藏在前） */
    private LocalDateTime createdAt;
}