package com.cooking.home.dto;

import com.cooking.common.constant.DishCategory;
import com.cooking.common.constant.DishFlavor;
import com.cooking.common.constant.SpicyLabels;
import com.cooking.recommend.dto.RecommendDishDto;

import java.util.List;
import java.util.Locale;

/**
 * 菜品视图 DTO，对齐小程序 models/recommend.ts 的 RecommendDishView：
 * 在原始菜谱字段之上补好渲染文案（分类短标签 / 口味 / 辣度 / 星级 / 评分文案 / 收藏与我的评分等），
 * 前端拿到后可直接渲染，无需再走 toRecommendDishView。
 *
 * @param id                 统一菜品 id
 * @param name               菜名
 * @param cuisine            菜系
 * @param category           荤素分类 key
 * @param flavor             口味 key
 * @param spicy              辣度 0~3
 * @param rating             展示评分（已并入当前用户评分）
 * @param ratingCount        展示人数（已并入当前用户）
 * @param description        推荐语 / 心得
 * @param emoji              封面 emoji
 * @param gradient           封面渐变背景
 * @param source             来源：official / user
 * @param userRecordId       用户分享对应的记录 id
 * @param authorName         用户分享作者昵称
 * @param coverImage         封面图 URL
 * @param publishedAt        发布时间（毫秒时间戳）
 * @param ingredientImages   配料图 URL 列表（已清洗）
 * @param videoUrl           做菜视频 URL（空串表示没有）
 * @param categoryShortLabel 荤素短标签，如「荤菜」
 * @param flavorLabel        口味中文名，如「麻辣」
 * @param flavorEmoji        口味 emoji
 * @param spicyText          辣度展示文案，如「🌶️🌶️」
 * @param stars              星级字符串，如「★★★★★」
 * @param ratingText         评分文案，固定一位小数，如「4.9」
 * @param ratingCountText    人数文案，如「4102」「1.2万」
 * @param isUserDish         是否用户自己发布到首页的菜
 * @param isFavorite         当前用户是否已收藏
 * @param myRating           当前用户打过的星级，0 表示未评分
 * @param sourceLabel        来源文案：「平台推荐」/「XX · 我的分享」
 */
public record DishViewDto(String id, String name, String cuisine, String category, String flavor,
                          int spicy, double rating, int ratingCount, String description,
                          String emoji, String gradient, String source, String userRecordId,
                          String authorName, String coverImage, Long publishedAt,
                          List<String> ingredientImages, String videoUrl,
                          String categoryShortLabel, String flavorLabel, String flavorEmoji,
                          String spicyText, String stars, String ratingText, String ratingCountText,
                          boolean isUserDish, boolean isFavorite, int myRating, String sourceLabel) {

    /**
     * 与小程序 toRecommendDishView 一致的视图组装逻辑。
     *
     * @param dish       原始菜谱 DTO
     * @param isFavorite 当前用户是否已收藏
     * @param myRating   当前用户打过的星级（0 表示未评分）
     * @return 可直接渲染的视图 DTO
     */
    public static DishViewDto from(RecommendDishDto dish, boolean isFavorite, int myRating) {
        double rating = Math.max(0, Math.min(5, dish.rating()));
        int starCount = (int) Math.round(rating);
        DishCategory category = DishCategory.fromKey(dish.category());
        DishFlavor flavor = DishFlavor.fromKey(dish.flavor());
        List<String> images = dish.ingredientImages() == null ? List.of()
                : dish.ingredientImages().stream().filter(item -> item != null && !item.isBlank()).toList();
        String videoUrl = dish.videoUrl() == null ? "" : dish.videoUrl().trim();
        boolean isUserDish = "user".equals(dish.source());
        int safeMyRating = Math.max(0, Math.min(5, myRating));
        String authorName = dish.authorName() == null || dish.authorName().isBlank() ? "我" : dish.authorName();
        return new DishViewDto(
                dish.id(), dish.name(), dish.cuisine(), dish.category(), dish.flavor(),
                dish.spicy(), rating, dish.ratingCount(), dish.description(),
                dish.emoji(), dish.gradient(), dish.source(), dish.userRecordId(),
                dish.authorName(), dish.coverImage(), dish.publishedAt(),
                images, videoUrl,
                category.shortLabel(), flavor.label(), flavor.emoji(),
                SpicyLabels.text(dish.spicy()),
                "★".repeat(starCount) + "☆".repeat(5 - starCount),
                String.format(Locale.ROOT, "%.1f", rating),
                formatCount(dish.ratingCount()),
                isUserDish, isFavorite, safeMyRating,
                isUserDish ? authorName + " · 我的分享" : "平台推荐");
    }

    /**
     * 人数文案格式化：12345 → 「1.2万」，4102 → 「4102」。
     *
     * @param count 人数
     * @return 展示文案
     */
    private static String formatCount(int count) {
        int safe = Math.max(0, count);
        if (safe >= 10000) return String.format(Locale.ROOT, "%.1f万", safe / 10000.0);
        return String.valueOf(safe);
    }
}