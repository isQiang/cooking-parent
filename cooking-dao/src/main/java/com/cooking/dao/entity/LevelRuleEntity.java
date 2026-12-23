package com.cooking.dao.entity;

import lombok.Data;

/**
 * 小炒等级规则实体，对应表 level_rules。
 * 称号按「已展示到首页的菜品数量 + 平均评分」逐级达成。
 */
@Data
public class LevelRuleEntity {
    /** 等级 1~10（主键） */
    private Integer level;
    /** 称号名称，如「小炒新秀」「一代宗师」 */
    private String label;
    /** 需发布到首页的菜品数量（达到即可，含等于） */
    private Integer minPublished;
    /** 需已发布菜品的平均评分；null 表示该级只看数量 */
    private Double minAvgRating;
}