package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜品评分实体，对应表 dish_ratings。
 * 同一用户对同一菜品只保留最新评分（唯一键 user_id + dish_id，upsert 更新）。
 */
@Data
public class DishRatingEntity {
    /** 评分记录 id（自增主键） */
    private Long id;
    /** 评分用户 id */
    private Long userId;
    /** 统一菜品 id：官方 rec-xxx / 用户 user-{记录id} */
    private String dishId;
    /** 星级 1~5 */
    private Integer rating;
    /** 首次评分时间 */
    private LocalDateTime createdAt;
    /** 最近改分时间 */
    private LocalDateTime updatedAt;
}