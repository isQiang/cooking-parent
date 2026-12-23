package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户做菜记录实体，对应表 dish_records。
 * 小程序「记一道菜 / 我的做菜记录」的核心数据。
 */
@Data
public class DishRecordEntity {
    /** 记录 id（自增主键，接口侧转字符串下发） */
    private Long id;
    /** 所属用户 id */
    private Long userId;
    /** 菜名（前端最长 20 字） */
    private String name;
    /** 荤素分类：meat / veg / egg / other */
    private String category;
    /** 辣度：0 不辣 / 1 微辣 / 2 中辣 / 3 特辣 */
    private Integer spicy;
    /** 评分 1~5 星 */
    private Integer rating;
    /** 下厨心得（前端最长 120 字） */
    private String note;
    /** 配菜图 URL 列表（JSON 列，最多 6 张） */
    private List<String> images;
    /** 流程图 URL 列表（JSON 列，最多 10 张） */
    private List<String> steps;
    /** 流程视频 URL，最多 1 个，空串表示没有 */
    private String video;
    /** 是否展示到首页（计入等级发布数量） */
    private Boolean isPublic;
    /** 是否拿手好菜（上限见 app_configs.specialty_limit，默认 3） */
    private Boolean isSpecialty;
    /** 创建时间（数据库默认 CURRENT_TIMESTAMP） */
    private LocalDateTime createdAt;
    /** 最近更新时间 */
    private LocalDateTime updatedAt;
}