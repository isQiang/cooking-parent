package com.cooking.recommend.dto;

import com.cooking.dao.entity.RecommendDishEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * 推荐菜谱 DTO，对齐小程序 models/recommend.ts 的 RecommendDish。
 * source：official 平台推荐 / user 用户分享；用户分享时附带 userRecordId / authorName 等字段。
 *
 * @param id               统一菜品 id：官方 rec-xxx / 用户 user-{记录id}
 * @param name             菜名
 * @param cuisine          菜系，如「川菜」；用户分享固定「我的分享」
 * @param category         荤素分类：meat / veg / egg / other
 * @param flavor           口味：home / sweet_sour / sour_spicy / mala / garlic / light / sauce
 * @param spicy            辣度 0~3
 * @param rating           星级评分 0~5，可带一位小数
 * @param ratingCount      做过 / 收藏人数（评分相同时的排序依据）
 * @param description      一句话推荐语 / 用户心得
 * @param emoji            封面 emoji
 * @param gradient         封面渐变背景
 * @param source           来源：official / user
 * @param userRecordId     用户分享时对应的做菜记录 id（官方菜为 null）
 * @param authorName       用户分享时的作者昵称（官方菜为 null）
 * @param coverImage       封面图 URL（可选，空时前端回退 emoji + 渐变）
 * @param publishedAt      用户分享时的发布时间（毫秒时间戳，官方菜为 null）
 * @param ingredientImages 配料图 URL 列表
 * @param videoUrl         做菜视频 URL，空串表示没有
 */
public record RecommendDishDto(String id, String name, String cuisine, String category, String flavor,
                               int spicy, double rating, int ratingCount, String description,
                               String emoji, String gradient, String source, String userRecordId,
                               String authorName, String coverImage, Long publishedAt,
                               List<String> ingredientImages, String videoUrl) {

    /**
     * 平台推荐菜实体 → DTO（source 固定 official）。
     *
     * @param entity 推荐菜谱实体
     * @return 菜谱 DTO
     */
    public static RecommendDishDto fromOfficial(RecommendDishEntity entity) {
        return new RecommendDishDto(
                entity.getId(),
                entity.getName(),
                entity.getCuisine(),
                entity.getCategory(),
                entity.getFlavor(),
                entity.getSpicy() == null ? 0 : entity.getSpicy(),
                entity.getRating() == null ? 0 : entity.getRating(),
                entity.getRatingCount() == null ? 0 : entity.getRatingCount(),
                entity.getDescription() == null ? "" : entity.getDescription(),
                entity.getEmoji() == null ? "" : entity.getEmoji(),
                entity.getGradient() == null ? "" : entity.getGradient(),
                "official",
                null,
                null,
                entity.getCoverImage() == null || entity.getCoverImage().isBlank() ? null : entity.getCoverImage(),
                null,
                entity.getIngredientImages() == null ? new ArrayList<>() : entity.getIngredientImages(),
                entity.getVideoUrl() == null ? "" : entity.getVideoUrl());
    }

    /**
     * 复制并替换展示评分 / 人数（用户评分并入平均分时使用，其余字段不变）。
     *
     * @param newRating      新的展示评分
     * @param newRatingCount 新的展示人数
     * @return 替换评分后的新 DTO
     */
    public RecommendDishDto withRating(double newRating, int newRatingCount) {
        return new RecommendDishDto(id, name, cuisine, category, flavor, spicy, newRating, newRatingCount,
                description, emoji, gradient, source, userRecordId, authorName, coverImage, publishedAt,
                ingredientImages, videoUrl);
    }
}