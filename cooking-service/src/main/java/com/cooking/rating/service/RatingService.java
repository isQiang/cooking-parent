package com.cooking.rating.service;

import com.cooking.common.exception.BusinessException;
import com.cooking.dao.entity.DishRatingEntity;
import com.cooking.dao.entity.DishRecordEntity;
import com.cooking.dao.manager.DishRecordManager;
import com.cooking.dao.manager.RatingManager;
import com.cooking.home.dto.DishViewDto;
import com.cooking.home.service.DishViewAssembler;
import com.cooking.recommend.dto.RecommendDishDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 评分服务，对齐小程序 services/feed.ts 的 rateDish：
 * 平台菜：评分存 dish_ratings，展示时并入平均分；
 * 用户自己的菜：同时把评分写回做菜记录（影响等级平均分）。
 */
@Service
public class RatingService {
    private final RatingManager ratings;
    private final DishRecordManager records;
    private final DishViewAssembler assembler;

    public RatingService(RatingManager ratings, DishRecordManager records, DishViewAssembler assembler) {
        this.ratings = ratings;
        this.records = records;
        this.assembler = assembler;
    }

    /**
     * 给菜品打 1~5 星（重复打分覆盖旧分）。
     *
     * @param userId 用户 id
     * @param dishId 统一菜品 id
     * @param rating 星级（收敛到 1~5）
     * @return 更新后的菜品视图
     * @throws BusinessException 404 菜品不存在
     */
    @Transactional
    public DishViewDto rate(Long userId, String dishId, int rating) {
        int star = Math.max(1, Math.min(5, rating));
        RecommendDishDto target = assembler.resolve(dishId, userId, true);
        if (target == null) throw new BusinessException(404, "菜品不存在");

        DishRatingEntity entity = new DishRatingEntity();
        entity.setUserId(userId);
        entity.setDishId(dishId);
        entity.setRating(star);
        ratings.upsert(entity);

        if ("user".equals(target.source()) && target.userRecordId() != null) {
            long recordId = Long.parseLong(target.userRecordId());
            records.updateRating(recordId, userId, star);
            // 重新取记录，保证返回的是最新评分
            DishRecordEntity fresh = records.findByIdAndUser(recordId, userId);
            if (fresh != null) {
                target = assembler.toUserDish(fresh, assembler.nicknameOf(userId));
            }
        }
        return assembler.decorate(target, assembler.loadMeta(userId));
    }
}