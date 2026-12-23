package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 首页轮播图实体，对应表 banners。
 */
@Data
public class BannerEntity {
    /** 轮播图 id，如 banner-quick */
    private String id;
    /** 左上角小标签，如「本周主题」 */
    private String tag;
    /** 主标题 */
    private String title;
    /** 副标题 / 描述 */
    private String subtitle;
    /** 无图时的装饰 emoji */
    private String emoji;
    /** 无图时的渐变背景 */
    private String gradient;
    /** 图片 URL（可选，为空时前端展示渐变卡片） */
    private String imageUrl;
    /** 点击跳转路径（可选） */
    private String linkUrl;
    /** 排序（越小越靠前） */
    private Integer sortOrder;
    /** 状态：1 启用 / 0 停用 */
    private Integer status;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 最近更新时间 */
    private LocalDateTime updatedAt;
}