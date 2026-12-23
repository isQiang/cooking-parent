package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 平台推荐菜谱实体，对应表 recommend_dishes。
 * 由运营配置，首页 / 推荐页的官方菜来源。
 */
@Data
public class RecommendDishEntity {
    /** 字符串主键，如 rec-cola-wings（与小程序 mock id 一致） */
    private String id;
    /** 菜名 */
    private String name;
    /** 菜系，如「川菜」「家常菜」 */
    private String cuisine;
    /** 荤素分类：meat / veg / egg / other */
    private String category;
    /** 口味：home / sweet_sour / sour_spicy / mala / garlic / light / sauce */
    private String flavor;
    /** 辣度 0~3 */
    private Integer spicy;
    /** 星级评分 0~5，一位小数 */
    private Double rating;
    /** 做过 / 收藏人数（评分相同时的排序依据） */
    private Integer ratingCount;
    /** 一句话推荐语 */
    private String description;
    /** 封面 emoji */
    private String emoji;
    /** 封面渐变背景 */
    private String gradient;
    /** 封面图 URL（可选，优先于 emoji + 渐变） */
    private String coverImage;
    /** 配料图 URL 列表（JSON 列） */
    private List<String> ingredientImages;
    /** 做菜视频 URL，空串表示没有 */
    private String videoUrl;
    /** 运营排序（越小越靠前） */
    private Integer sortOrder;
    /** 状态：1 上架 / 0 下架 */
    private Integer status;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 最近更新时间 */
    private LocalDateTime updatedAt;
}