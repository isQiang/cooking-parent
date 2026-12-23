package com.cooking.favorite.service;

import com.cooking.common.exception.BusinessException;
import com.cooking.config.service.AppConfigService;
import com.cooking.dao.entity.DishFavoriteEntity;
import com.cooking.dao.manager.FavoriteManager;
import com.cooking.favorite.dto.FavoriteToggleDto;
import com.cooking.home.dto.DishViewDto;
import com.cooking.home.service.DishViewAssembler;
import com.cooking.recommend.dto.RecommendDishDto;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 收藏服务，对齐小程序 services/feed.ts 的收藏相关函数：
 * 切换收藏（上限可配置，超出淘汰最旧）/ 收藏列表（最新在前）/ 收藏 id 列表。
 */
@Service
public class FavoriteService {
    private final FavoriteManager favorites;
    private final DishViewAssembler assembler;
    private final AppConfigService configs;

    public FavoriteService(FavoriteManager favorites, DishViewAssembler assembler, AppConfigService configs) {
        this.favorites = favorites;
        this.assembler = assembler;
        this.configs = configs;
    }

    /**
     * 切换收藏状态：已收藏则取消，未收藏则添加（达到上限时先淘汰最旧的一条）。
     *
     * @param userId 用户 id
     * @param dishId 统一菜品 id
     * @return 切换后的收藏状态
     * @throws BusinessException 400 id 为空；404 菜品不存在
     */
    public FavoriteToggleDto toggle(Long userId, String dishId) {
        if (dishId == null || dishId.isBlank()) throw new BusinessException(400, "菜品 id 不能为空");
        if (assembler.resolve(dishId, userId, true) == null) throw new BusinessException(404, "菜品不存在");

        DishFavoriteEntity existing = favorites.findByUserAndDish(userId, dishId);
        if (existing != null) {
            favorites.deleteByUserAndDish(userId, dishId);
            return new FavoriteToggleDto(false);
        }
        int limit = configs.getInt("favorite_limit", 200);
        if (favorites.countByUser(userId) >= limit) {
            favorites.deleteOldestBeyond(userId, limit - 1);
        }
        DishFavoriteEntity entity = new DishFavoriteEntity();
        entity.setUserId(userId);
        entity.setDishId(dishId);
        favorites.insert(entity);
        return new FavoriteToggleDto(true);
    }

    /**
     * 我的收藏列表：按收藏顺序（最新在前）；已删除 / 下架的菜自动跳过。
     *
     * @param userId 用户 id
     * @return 菜品视图列表
     */
    public List<DishViewDto> list(Long userId) {
        DishViewAssembler.Meta meta = assembler.loadMeta(userId);
        List<DishViewDto> result = new ArrayList<>();
        for (DishFavoriteEntity favorite : favorites.listByUser(userId)) {
            RecommendDishDto dish = assembler.resolve(favorite.getDishId(), userId, true);
            if (dish == null) continue;
            result.add(assembler.decorate(dish, meta));
        }
        return result;
    }

    /**
     * 收藏 id 列表（最新在前，「我的」页统计数量用）。
     *
     * @param userId 用户 id
     * @return 统一菜品 id 列表
     */
    public List<String> ids(Long userId) {
        return favorites.listByUser(userId).stream().map(DishFavoriteEntity::getDishId).toList();
    }

    /**
     * 收藏数量。
     *
     * @param userId 用户 id
     * @return 收藏条数
     */
    public int count(Long userId) {
        return favorites.countByUser(userId);
    }
}