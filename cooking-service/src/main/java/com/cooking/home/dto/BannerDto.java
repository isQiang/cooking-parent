package com.cooking.home.dto;

import com.cooking.dao.entity.BannerEntity;

/**
 * 首页轮播图 DTO，对齐小程序 models/banner.ts 的 BannerItem。
 *
 * @param id       轮播图 id
 * @param tag      左上角小标签，如「本周主题」
 * @param title    主标题
 * @param subtitle 副标题 / 描述
 * @param emoji    无图时的装饰 emoji
 * @param gradient 无图时的渐变背景
 * @param imageUrl 图片 URL（空串时前端展示渐变卡片）
 * @param linkUrl  点击跳转路径（空串时前端只弹提示）
 */
public record BannerDto(String id, String tag, String title, String subtitle, String emoji,
                        String gradient, String imageUrl, String linkUrl) {

    /**
     * 实体 → DTO。
     *
     * @param entity 轮播图实体
     * @return 轮播图 DTO
     */
    public static BannerDto from(BannerEntity entity) {
        return new BannerDto(entity.getId(), entity.getTag(), entity.getTitle(), entity.getSubtitle(),
                entity.getEmoji(), entity.getGradient(),
                entity.getImageUrl() == null ? "" : entity.getImageUrl(),
                entity.getLinkUrl() == null ? "" : entity.getLinkUrl());
    }
}