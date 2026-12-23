package com.cooking.home.service;

import com.cooking.common.constant.DishCategory;
import com.cooking.common.util.TimeUtils;
import com.cooking.dao.entity.DishFavoriteEntity;
import com.cooking.dao.entity.DishRatingEntity;
import com.cooking.dao.entity.DishRecordEntity;
import com.cooking.dao.entity.RecommendDishEntity;
import com.cooking.dao.entity.UserEntity;
import com.cooking.dao.manager.DishRecordManager;
import com.cooking.dao.manager.FavoriteManager;
import com.cooking.dao.manager.RatingManager;
import com.cooking.dao.manager.RecommendDishManager;
import com.cooking.dao.manager.UserManager;
import com.cooking.home.dto.DishViewDto;
import com.cooking.recommend.dto.RecommendDishDto;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 菜品视图组装器：首页 / 收藏 / 评分 / 拿手好菜共用的「统一 id 解析 + 个性化装饰」逻辑，
 * 与小程序 services/feed.ts 的 recordToDish / decorate / findHomeDish 行为保持一致。
 */
@Component
public class DishViewAssembler {
    private final RecommendDishManager recommendDishes;
    private final DishRecordManager dishRecords;
    private final FavoriteManager favorites;
    private final RatingManager ratings;
    private final UserManager users;

    public DishViewAssembler(RecommendDishManager recommendDishes, DishRecordManager dishRecords,
                             FavoriteManager favorites, RatingManager ratings, UserManager users) {
        this.recommendDishes = recommendDishes;
        this.dishRecords = dishRecords;
        this.favorites = favorites;
        this.ratings = ratings;
        this.users = users;
    }

    /**
     * 当前用户的个性化状态集合。
     *
     * @param favoriteIds 收藏的统一菜品 id 集合
     * @param ratings     统一菜品 id → 我打过的星级（1~5）
     */
    public record Meta(Set<String> favoriteIds, Map<String, Integer> ratings) {
    }

    /**
     * 加载当前用户的收藏集合与评分表（匿名时为空）。
     *
     * @param userId 用户 id，可为 null（匿名）
     * @return 个性化状态
     */
    public Meta loadMeta(Long userId) {
        if (userId == null) return new Meta(Set.of(), Map.of());
        Set<String> favs = favorites.listByUser(userId).stream()
                .map(DishFavoriteEntity::getDishId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, Integer> rat = ratings.listByUser(userId).stream()
                .collect(Collectors.toMap(DishRatingEntity::getDishId, DishRatingEntity::getRating, (a, b) -> a));
        return new Meta(favs, rat);
    }

    /**
     * 用户展示昵称：昵称 → 用户名 → 默认昵称「掌勺小当家」。
     *
     * @param userId 用户 id，可为 null
     * @return 展示昵称
     */
    public String nicknameOf(Long userId) {
        if (userId == null) return "我";
        UserEntity user = users.findById(userId);
        if (user == null) return "我";
        if (user.getNickname() != null && !user.getNickname().isBlank()) return user.getNickname();
        if (user.getUsername() != null && !user.getUsername().isBlank()) return user.getUsername();
        return "掌勺小当家";
    }

    /**
     * 用户做菜记录 → 统一菜谱结构（对齐小程序 recordToDish）。
     *
     * @param record     做菜记录实体
     * @param authorName 作者展示昵称
     * @return 统一菜谱 DTO（source=user，id=user-{记录id}）
     */
    public RecommendDishDto toUserDish(DishRecordEntity record, String authorName) {
        DishCategory category = DishCategory.fromKey(record.getCategory());
        List<String> images = record.getImages() == null ? List.of() : record.getImages();
        String note = record.getNote() == null ? "" : record.getNote();
        return new RecommendDishDto(
                "user-" + record.getId(),
                record.getName(),
                "我的分享",
                record.getCategory(),
                "home",
                record.getSpicy() == null ? 0 : record.getSpicy(),
                record.getRating() == null ? 3 : record.getRating(),
                1,
                note.isBlank() ? "这道菜还没有写心得～" : note,
                category.emoji(),
                category.gradient(),
                "user",
                String.valueOf(record.getId()),
                authorName,
                images.isEmpty() ? "" : images.get(0),
                TimeUtils.toMillis(record.getCreatedAt()),
                images,
                record.getVideo() == null ? "" : record.getVideo());
    }

    /**
     * 统一 id → 菜谱：官方 rec-xxx 查上架推荐菜；user-{记录id} 查当前用户自己的记录。
     *
     * @param dishId        统一菜品 id
     * @param userId        当前用户 id（解析用户菜时必需）
     * @param includePrivate true 时包含未展示到首页的记录（详情页 / 收藏兜底用）
     * @return 菜谱 DTO；不存在 / 已下架 / 无权查看时返回 null
     */
    public RecommendDishDto resolve(String dishId, Long userId, boolean includePrivate) {
        if (dishId == null || dishId.isBlank()) return null;
        if (dishId.startsWith("user-")) {
            if (userId == null) return null;
            long recordId;
            try {
                recordId = Long.parseLong(dishId.substring(5));
            } catch (NumberFormatException e) {
                return null;
            }
            DishRecordEntity record = dishRecords.findByIdAndUser(recordId, userId);
            if (record == null) return null;
            if (!includePrivate && !Boolean.TRUE.equals(record.getIsPublic())) return null;
            return toUserDish(record, nicknameOf(userId));
        }
        RecommendDishEntity entity = recommendDishes.findById(dishId);
        if (entity == null || entity.getStatus() == null || entity.getStatus() != 1) return null;
        return RecommendDishDto.fromOfficial(entity);
    }

    /**
     * 补上「我的评分 / 是否收藏」并计算展示评分（对齐小程序 decorate）：
     * 平台菜：我的评分并入平均分、人数 +1；用户自己的菜：记录评分已在打分时更新，直接展示。
     *
     * @param dish 原始菜谱 DTO
     * @param meta 当前用户的收藏 / 评分状态
     * @return 可直接渲染的视图 DTO
     */
    public DishViewDto decorate(RecommendDishDto dish, Meta meta) {
        int savedRating = meta.ratings().getOrDefault(dish.id(), 0);
        boolean isUserDish = "user".equals(dish.source());
        double rating = dish.rating();
        int ratingCount = dish.ratingCount();
        if (savedRating > 0 && !isUserDish) {
            ratingCount = dish.ratingCount() + 1;
            rating = round1((dish.rating() * dish.ratingCount() + savedRating) / (double) ratingCount);
        }
        int myRating = savedRating > 0 ? savedRating : (isUserDish ? (int) Math.round(dish.rating()) : 0);
        return DishViewDto.from(dish.withRating(rating, ratingCount), meta.favoriteIds().contains(dish.id()), myRating);
    }

    /**
     * 评分保留一位小数。
     *
     * @param value 原始评分
     * @return 一位小数评分
     */
    public static double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }
}