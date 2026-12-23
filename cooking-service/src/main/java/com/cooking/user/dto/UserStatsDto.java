package com.cooking.user.dto;

import java.util.List;

/**
 * 「我的」页统计 DTO：
 * 前半部分对齐小程序 services/dish.ts 的 DishStats，
 * 附加收藏 / 拿手 / 记录数量与等级信息（对齐 models/level.ts 的 LevelInfo）。
 *
 * @param total            收录的小炒总数
 * @param avgRating        平均评分（一位小数字符串）；没有记录时为「—」
 * @param topCategory      做得最多的分类名称；没有记录时为「—」
 * @param topCategoryEmoji 做得最多的分类 emoji；没有记录时为 🍳
 * @param topCategoryKey   做得最多的分类 key；没有记录时为空串
 * @param recordCount      记录条数（「我的做菜记录」菜单右侧数字）
 * @param specialtyCount   已设为拿手好菜的数量
 * @param favoriteCount    收藏数量
 * @param publicCount      已展示到首页的数量
 * @param levelInfo        当前称号与升级进度
 */
public record UserStatsDto(int total, String avgRating, String topCategory, String topCategoryEmoji,
                           String topCategoryKey, int recordCount, int specialtyCount, int favoriteCount,
                           int publicCount, LevelInfoDto levelInfo) {

    /**
     * 等级信息，对齐小程序 models/level.ts 的 LevelInfo。
     *
     * @param level            当前等级 1~10
     * @param label            当前称号，如「小炒新秀」
     * @param publishedCount   已发布到首页的菜品数量
     * @param publishedAvg     已发布菜品的平均评分；没有发布时为 0
     * @param publishedAvgText 平均评分文案（一位小数）；没有发布时为「—」
     * @param nextLabel        下一级称号；已满级时为空串
     * @param progressText     升级进度说明文案
     * @param rules            等级阶梯（带达成标记与条件文案）
     */
    public record LevelInfoDto(int level, String label, int publishedCount, double publishedAvg,
                               String publishedAvgText, String nextLabel, String progressText,
                               List<LevelRuleViewDto> rules) {
    }

    /**
     * 单级规则视图：规则字段 + 是否达成 + 条件文案。
     *
     * @param level         等级 1~10
     * @param label         称号名称
     * @param minPublished  需发布到首页的菜品数量
     * @param minAvgRating  需平均评分；null 表示只看数量
     * @param reached       当前用户是否已达成该级
     * @param conditionText 条件文案，如「发布 15 道 · 平均 ≥ 3.5 分」
     */
    public record LevelRuleViewDto(int level, String label, int minPublished, Double minAvgRating,
                                   boolean reached, String conditionText) {
    }
}