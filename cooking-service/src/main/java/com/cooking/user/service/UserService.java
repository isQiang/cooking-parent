package com.cooking.user.service;

import com.cooking.common.constant.DishCategory;
import com.cooking.common.exception.BusinessException;
import com.cooking.common.util.TimeUtils;
import com.cooking.dao.entity.DishRecordEntity;
import com.cooking.dao.entity.LevelRuleEntity;
import com.cooking.dao.entity.UserEntity;
import com.cooking.dao.manager.DishRecordManager;
import com.cooking.dao.manager.FavoriteManager;
import com.cooking.dao.manager.LevelRuleManager;
import com.cooking.dao.manager.UserManager;
import com.cooking.user.dto.UserProfileDto;
import com.cooking.user.dto.UserStatsDto;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 用户服务：个人资料读写 + 「我的」页统计 + 小炒等级计算。
 * 资料清洗与等级规则均与小程序 services/user.ts、models/level.ts 保持一致。
 */
@Service
public class UserService {
    /** 默认昵称（未设置时兜底） */
    private static final String DEFAULT_NICKNAME = "掌勺小当家";
    /** 默认文字头像占位字 */
    private static final String DEFAULT_AVATAR_TEXT = "炒";
    /** 默认文字头像渐变背景 */
    private static final String DEFAULT_GRADIENT = "linear-gradient(135deg, #FF9A5C 0%, #E8552D 100%)";
    /** 默认个性签名 */
    private static final String DEFAULT_BIO = "认真对待每一顿家常饭";
    /** 昵称最大字数 */
    private static final int NICKNAME_MAX = 12;
    /** 简介最大字数 */
    private static final int BIO_MAX = 40;

    private final UserManager users;
    private final DishRecordManager records;
    private final FavoriteManager favorites;
    private final LevelRuleManager levelRules;

    public UserService(UserManager users, DishRecordManager records, FavoriteManager favorites,
                       LevelRuleManager levelRules) {
        this.users = users;
        this.records = records;
        this.favorites = favorites;
        this.levelRules = levelRules;
    }

    /**
     * 读取个人资料（空字段兜底默认值）。
     *
     * @param userId 用户 id
     * @return 资料 DTO
     * @throws BusinessException 401 用户不存在
     */
    public UserProfileDto profile(Long userId) {
        return toProfile(requireUser(userId));
    }

    /**
     * 更新资料：昵称去空格最长 12 字（空则保留原值）、简介最长 40 字、
     * 头像占位字始终取昵称首字（与小程序 updateUserProfile 一致）。
     *
     * @param userId    用户 id
     * @param nickname  新昵称（null 表示不改）
     * @param bio       新简介（null 表示不改）
     * @param avatarUrl 新头像 URL（null 表示不改，空串表示恢复文字头像）
     * @return 更新后的完整资料 DTO
     * @throws BusinessException 401 用户不存在
     */
    public UserProfileDto updateProfile(Long userId, String nickname, String bio, String avatarUrl) {
        UserEntity user = requireUser(userId);
        String currentNickname = firstNonBlank(user.getNickname(), user.getUsername(), DEFAULT_NICKNAME);

        String nextNickname = currentNickname;
        if (nickname != null) {
            String trimmed = nickname.trim();
            if (!trimmed.isEmpty()) nextNickname = trimmed.substring(0, Math.min(NICKNAME_MAX, trimmed.length()));
        }
        String nextBio = bio == null ? (user.getBio() == null ? "" : user.getBio()) : bio.trim();
        if (nextBio.length() > BIO_MAX) nextBio = nextBio.substring(0, BIO_MAX);
        String nextAvatarUrl = avatarUrl == null ? (user.getAvatarUrl() == null ? "" : user.getAvatarUrl()) : avatarUrl;
        String nextAvatarText = nextNickname.substring(0, 1);

        users.updateProfile(userId, nextNickname, nextBio, nextAvatarUrl, nextAvatarText);
        return toProfile(requireUser(userId));
    }

    /**
     * 「我的」页统计：收录数 / 平均分 / 最常做分类 + 收藏 / 拿手 / 发布数量 + 等级进度。
     *
     * @param userId 用户 id
     * @return 统计 DTO
     */
    public UserStatsDto stats(Long userId) {
        List<DishRecordEntity> all = records.listByUser(userId);
        int total = all.size();

        String avgRating = "—";
        String topCategory = "—";
        String topCategoryEmoji = "🍳";
        String topCategoryKey = "";
        if (total > 0) {
            double avg = all.stream().mapToInt(r -> r.getRating() == null ? 0 : r.getRating()).sum() / (double) total;
            avgRating = String.format(Locale.ROOT, "%.1f", avg);

            // 统计各分类数量；并列时取先遍历到的（与小程序 buildDishStats 一致）
            Map<String, Integer> counter = new LinkedHashMap<>();
            for (DishRecordEntity record : all) {
                counter.merge(record.getCategory(), 1, Integer::sum);
            }
            String bestKey = all.get(0).getCategory();
            int bestCount = 0;
            for (Map.Entry<String, Integer> entry : counter.entrySet()) {
                if (entry.getValue() > bestCount) {
                    bestCount = entry.getValue();
                    bestKey = entry.getKey();
                }
            }
            DishCategory category = DishCategory.fromKey(bestKey);
            topCategory = category.label();
            topCategoryEmoji = category.emoji();
            topCategoryKey = category.key();
        }

        int specialtyCount = (int) all.stream().filter(r -> Boolean.TRUE.equals(r.getIsSpecialty())).count();
        int publicCount = (int) all.stream().filter(r -> Boolean.TRUE.equals(r.getIsPublic())).count();
        int favoriteCount = favorites.countByUser(userId);
        return new UserStatsDto(total, avgRating, topCategory, topCategoryEmoji, topCategoryKey,
                total, specialtyCount, favoriteCount, publicCount, buildLevelInfo(all));
    }

    /**
     * 等级计算：只统计已展示到首页的记录，逐级达成（对齐 models/level.ts 的 buildLevelInfo）。
     *
     * @param all 用户全部记录
     * @return 等级信息（当前称号 / 进度文案 / 规则阶梯）
     */
    private UserStatsDto.LevelInfoDto buildLevelInfo(List<DishRecordEntity> all) {
        List<DishRecordEntity> published = all.stream().filter(r -> Boolean.TRUE.equals(r.getIsPublic())).toList();
        int publishedCount = published.size();
        double publishedAvg = publishedCount > 0
                ? published.stream().mapToInt(r -> r.getRating() == null ? 0 : r.getRating()).sum() / (double) publishedCount
                : 0;
        String publishedAvgText = publishedCount > 0 ? String.format(Locale.ROOT, "%.1f", publishedAvg) : "—";

        List<LevelRuleEntity> rules = levelRules.listAll();
        if (rules.isEmpty()) {
            return new UserStatsDto.LevelInfoDto(1, "小炒新秀", publishedCount, publishedAvg, publishedAvgText,
                    "", "", List.of());
        }
        int currentIndex = 0;
        for (int i = 0; i < rules.size(); i++) {
            if (isReached(rules.get(i), publishedCount, publishedAvg)) {
                currentIndex = i;
            } else {
                break;
            }
        }
        LevelRuleEntity current = rules.get(currentIndex);
        LevelRuleEntity next = currentIndex + 1 < rules.size() ? rules.get(currentIndex + 1) : null;

        String progressText;
        if (next == null) {
            progressText = "已发布 " + publishedCount + " 道菜 · 平均 " + publishedAvgText + " 分，已是最高等级";
        } else if (next.getMinAvgRating() == null) {
            int needCount = Math.max(0, next.getMinPublished() - publishedCount);
            progressText = "已发布 " + publishedCount + " 道，再发布 " + needCount + " 道升到「" + next.getLabel() + "」";
        } else {
            int needCount = Math.max(0, next.getMinPublished() - publishedCount);
            boolean avgReached = publishedCount > 0 && publishedAvg + 1e-9 >= next.getMinAvgRating();
            String needAvg = String.format(Locale.ROOT, "%.1f", next.getMinAvgRating());
            if (needCount > 0 && !avgReached) {
                progressText = "已发布 " + publishedCount + " 道（还差 " + needCount + " 道）· 平均 " + publishedAvgText
                        + " 分（需 ≥ " + needAvg + " 分）";
            } else if (needCount > 0) {
                progressText = "平均 " + publishedAvgText + " 分已达标 · 再发布 " + needCount + " 道升到「" + next.getLabel() + "」";
            } else {
                progressText = "已发布 " + publishedCount + " 道 · 平均 " + publishedAvgText + " 分，平均分达到 "
                        + needAvg + " 分升到「" + next.getLabel() + "」";
            }
        }

        List<UserStatsDto.LevelRuleViewDto> ruleViews = new ArrayList<>();
        for (LevelRuleEntity rule : rules) {
            ruleViews.add(new UserStatsDto.LevelRuleViewDto(rule.getLevel(), rule.getLabel(), rule.getMinPublished(),
                    rule.getMinAvgRating(), rule.getLevel() <= current.getLevel(), conditionText(rule)));
        }
        return new UserStatsDto.LevelInfoDto(current.getLevel(), current.getLabel(), publishedCount, publishedAvg,
                publishedAvgText, next == null ? "" : next.getLabel(), progressText, ruleViews);
    }

    /**
     * 判断某级条件是否达成（数量达标，且平均分达标或该级不看平均分）。
     *
     * @param rule  等级规则
     * @param count 已发布数量
     * @param avg   已发布菜品平均分
     * @return 是否达成
     */
    private static boolean isReached(LevelRuleEntity rule, int count, double avg) {
        if (count < rule.getMinPublished()) return false;
        return rule.getMinAvgRating() == null || avg + 1e-9 >= rule.getMinAvgRating();
    }

    /**
     * 等级条件文案，如「发布 15 道 · 平均 ≥ 3.5 分」「注册即获得」。
     *
     * @param rule 等级规则
     * @return 条件文案
     */
    private static String conditionText(LevelRuleEntity rule) {
        if (rule.getMinAvgRating() == null) {
            return rule.getMinPublished() == 0 ? "注册即获得" : "发布 " + rule.getMinPublished() + " 道";
        }
        return "发布 " + rule.getMinPublished() + " 道 · 平均 ≥ "
                + String.format(Locale.ROOT, "%.1f", rule.getMinAvgRating()) + " 分";
    }

    /**
     * 查用户，不存在抛 401。
     *
     * @param userId 用户 id
     * @return 用户实体
     */
    private UserEntity requireUser(Long userId) {
        UserEntity user = users.findById(userId);
        if (user == null) throw new BusinessException(401, "用户不存在");
        return user;
    }

    /**
     * 实体 → 资料 DTO（空字段兜底默认值）。
     *
     * @param user 用户实体
     * @return 资料 DTO
     */
    private static UserProfileDto toProfile(UserEntity user) {
        String nickname = firstNonBlank(user.getNickname(), user.getUsername(), DEFAULT_NICKNAME);
        String avatarText = firstNonBlank(user.getAvatarText(), nickname.substring(0, 1), DEFAULT_AVATAR_TEXT);
        String gradient = firstNonBlank(user.getAvatarGradient(), DEFAULT_GRADIENT);
        String bio = user.getBio() == null || user.getBio().isBlank() ? DEFAULT_BIO : user.getBio();
        String avatarUrl = user.getAvatarUrl() == null ? "" : user.getAvatarUrl();
        return new UserProfileDto(nickname, avatarUrl, avatarText, gradient, bio, TimeUtils.toMillis(user.getCreatedAt()));
    }

    /**
     * 返回第一个非空白字符串，全空时返回空串。
     *
     * @param values 候选值
     * @return 第一个非空白值
     */
    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value;
        }
        return "";
    }
}