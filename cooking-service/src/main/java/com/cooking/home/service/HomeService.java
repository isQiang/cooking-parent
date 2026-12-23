package com.cooking.home.service;

import com.cooking.common.constant.SpicyLabels;
import com.cooking.config.service.AppConfigService;
import com.cooking.dao.entity.AnnouncementEntity;
import com.cooking.dao.entity.BannerEntity;
import com.cooking.dao.entity.DishRecordEntity;
import com.cooking.dao.entity.RecommendDishEntity;
import com.cooking.dao.manager.AnnouncementManager;
import com.cooking.dao.manager.BannerManager;
import com.cooking.dao.manager.DishRecordManager;
import com.cooking.dao.manager.RecommendDishManager;
import com.cooking.home.dto.BannerDto;
import com.cooking.home.dto.DishViewDto;
import com.cooking.home.dto.HomeDishPageDto;
import com.cooking.recommend.dto.RecommendDishDto;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 首页服务：轮播图 / 公告 / 翻牌推荐 / 小炒列表（分页）/ 菜品详情。
 * 列表口径与小程序 services/feed.ts 一致：平台推荐菜 + 当前用户「展示到首页」的记录，
 * 按展示评分降序 → 人数降序排序；登录态可选（匿名只返回平台菜）。
 */
@Service
public class HomeService {
    /** 匿名翻牌默认三道菜（与小程序 FLIP_DISH_IDS 一致） */
    private static final List<String> DEFAULT_FLIP_IDS = List.of("rec-mapo-tofu", "rec-tomato-egg", "rec-pepper-pork");
    /** 翻牌推荐菜数量 */
    private static final int FLIP_COUNT = 3;
    /** 每页数量上限（防止恶意大分页） */
    private static final int MAX_PAGE_SIZE = 50;

    private final BannerManager banners;
    private final AnnouncementManager announcements;
    private final RecommendDishManager recommendDishes;
    private final DishRecordManager dishRecords;
    private final DishViewAssembler assembler;
    private final AppConfigService configs;

    public HomeService(BannerManager banners, AnnouncementManager announcements,
                       RecommendDishManager recommendDishes, DishRecordManager dishRecords,
                       DishViewAssembler assembler, AppConfigService configs) {
        this.banners = banners;
        this.announcements = announcements;
        this.recommendDishes = recommendDishes;
        this.dishRecords = dishRecords;
        this.assembler = assembler;
        this.configs = configs;
    }

    /**
     * 轮播图列表（启用中，按运营排序）。
     *
     * @return 轮播图 DTO 列表
     */
    public List<BannerDto> banners() {
        return banners.listEnabled().stream().map(BannerDto::from).toList();
    }

    /**
     * 小公告栏内容列表（启用中，按运营排序）。
     *
     * @return 公告文案列表
     */
    public List<String> announcements() {
        return announcements.listEnabled().stream().map(AnnouncementEntity::getContent).toList();
    }

    /**
     * 翻牌「今天吃什么」：返回 3 道菜。
     * 登录后按口味画像加权（打过的星级 + 收藏的口味），匿名或无画像时用默认三道菜。
     *
     * @param userId 当前用户 id，可为 null（匿名）
     * @return 3 道推荐菜谱 DTO
     */
    public List<RecommendDishDto> flipDishes(Long userId) {
        List<RecommendDishEntity> all = recommendDishes.listEnabled();
        if (all.isEmpty()) return List.of();

        if (userId != null) {
            Map<String, Integer> flavorScore = new HashMap<>();
            DishViewAssembler.Meta meta = assembler.loadMeta(userId);
            for (Map.Entry<String, Integer> entry : meta.ratings().entrySet()) {
                RecommendDishEntity dish = findOfficial(all, entry.getKey());
                if (dish != null) flavorScore.merge(dish.getFlavor(), entry.getValue(), Integer::sum);
            }
            for (String favoriteId : meta.favoriteIds()) {
                RecommendDishEntity dish = findOfficial(all, favoriteId);
                if (dish != null) flavorScore.merge(dish.getFlavor(), 3, Integer::sum);
            }
            if (!flavorScore.isEmpty()) {
                return all.stream()
                        .sorted(Comparator
                                .comparingInt((RecommendDishEntity d) -> flavorScore.getOrDefault(d.getFlavor(), 0)).reversed()
                                .thenComparing(Comparator.comparingDouble((RecommendDishEntity d) -> d.getRating() == null ? 0 : d.getRating()).reversed())
                                .thenComparing(Comparator.comparingInt((RecommendDishEntity d) -> d.getRatingCount() == null ? 0 : d.getRatingCount()).reversed()))
                        .limit(FLIP_COUNT)
                        .map(RecommendDishDto::fromOfficial)
                        .toList();
            }
        }

        List<RecommendDishDto> picked = new ArrayList<>();
        for (String id : DEFAULT_FLIP_IDS) {
            RecommendDishEntity dish = findOfficial(all, id);
            if (dish != null) picked.add(RecommendDishDto.fromOfficial(dish));
        }
        // 默认菜被下架时，用评分最高的菜补齐到 3 道
        for (RecommendDishEntity dish : all) {
            if (picked.size() >= FLIP_COUNT) break;
            boolean exists = picked.stream().anyMatch(item -> item.id().equals(dish.getId()));
            if (!exists) picked.add(RecommendDishDto.fromOfficial(dish));
        }
        return picked;
    }

    /**
     * 首页小炒列表：筛选 + 个性化装饰 + 评分降序 + 分页（页码越界自动收敛，与小程序一致）。
     *
     * @param keyword  菜名模糊关键词（可空）
     * @param category 荤素分类（可空 / all）
     * @param spicy    辣度筛选：'all' / 空表示不限，否则 0~3
     * @param flavor   口味（可空 / all）
     * @param page     页码（从 1 开始，可空默认 1）
     * @param pageSize 每页数量（可空默认读配置，上限 50）
     * @param userId   当前用户 id，可为 null（匿名只返回平台菜）
     * @return 分页结果（list / total / page / pageSize / totalPages）
     */
    public HomeDishPageDto feed(String keyword, String category, String spicy, String flavor,
                                Integer page, Integer pageSize, Long userId) {
        int size = Math.max(1, Math.min(MAX_PAGE_SIZE, pageSize == null ? configs.getInt("home_page_size", 10) : pageSize));

        List<RecommendDishDto> all = new ArrayList<>(
                recommendDishes.listEnabled().stream().map(RecommendDishDto::fromOfficial).toList());
        if (userId != null) {
            String authorName = assembler.nicknameOf(userId);
            for (DishRecordEntity record : dishRecords.listPublicByUser(userId)) {
                all.add(assembler.toUserDish(record, authorName));
            }
        }

        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        Integer spicyLevel = SpicyLabels.parseFilter(spicy);
        List<RecommendDishDto> filtered = all.stream().filter(dish -> {
            if (!kw.isEmpty() && !dish.name().toLowerCase(Locale.ROOT).contains(kw)) return false;
            if (category != null && !category.isBlank() && !"all".equals(category) && !category.equals(dish.category())) return false;
            if (spicyLevel != null && dish.spicy() != spicyLevel) return false;
            if (flavor != null && !flavor.isBlank() && !"all".equals(flavor) && !flavor.equals(dish.flavor())) return false;
            return true;
        }).toList();

        DishViewAssembler.Meta meta = assembler.loadMeta(userId);
        List<DishViewDto> views = new ArrayList<>(filtered.stream().map(dish -> assembler.decorate(dish, meta)).toList());
        // 稳定排序：评分降序 → 人数降序（完全并列时保持「平台菜在前、用户记录按时间倒序」的原始顺序）
        views.sort(Comparator.comparingDouble(DishViewDto::rating).reversed()
                .thenComparing(Comparator.comparingInt(DishViewDto::ratingCount).reversed()));

        int total = views.size();
        int totalPages = Math.max(1, (total + size - 1) / size);
        int current = Math.min(Math.max(1, page == null ? 1 : page), totalPages);
        int start = (current - 1) * size;
        List<DishViewDto> list = new ArrayList<>(views.subList(Math.min(start, total), Math.min(start + size, total)));
        return new HomeDishPageDto(list, total, current, size, totalPages);
    }

    /**
     * 菜品详情：含自己的全部记录（收藏 / 详情兜底）。
     *
     * @param dishId 统一菜品 id（rec-xxx / user-{记录id}）
     * @param userId 当前用户 id，可为 null
     * @return 菜品视图；不存在时返回 null（前端展示空状态）
     */
    public DishViewDto detail(String dishId, Long userId) {
        RecommendDishDto dish = assembler.resolve(dishId, userId, true);
        if (dish == null) return null;
        return assembler.decorate(dish, assembler.loadMeta(userId));
    }

    /**
     * 在已加载的官方菜列表中按 id 查找（跳过用户菜 id）。
     *
     * @param all 官方菜列表
     * @param id  菜品 id
     * @return 匹配的官方菜，找不到返回 null
     */
    private static RecommendDishEntity findOfficial(List<RecommendDishEntity> all, String id) {
        if (id == null || id.startsWith("user-")) return null;
        return all.stream().filter(item -> item.getId().equals(id)).findFirst().orElse(null);
    }
}