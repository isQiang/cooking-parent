package com.cooking.dish.service;

import com.cooking.common.constant.DishCategory;
import com.cooking.common.constant.SpicyLabels;
import com.cooking.common.exception.BusinessException;
import com.cooking.config.service.AppConfigService;
import com.cooking.dao.entity.DishRecordEntity;
import com.cooking.dao.manager.DishRecordManager;
import com.cooking.dao.manager.FavoriteManager;
import com.cooking.dao.manager.RatingManager;
import com.cooking.dish.dto.DishRecordDto;
import com.cooking.dish.dto.DishSaveRequest;
import com.cooking.home.dto.DishViewDto;
import com.cooking.home.service.DishViewAssembler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 做菜记录服务，对齐小程序 services/dish.ts：
 * 增删改查 / 展示到首页开关 / 拿手好菜开关（上限可配置）/ 拿手好菜列表。
 * 编辑仅允许「仅自己可见 且 不是拿手好菜」的记录。
 */
@Service
public class DishService {
    /** 配菜图数量上限 */
    private static final int MAX_IMAGES = 6;
    /** 流程图数量上限 */
    private static final int MAX_STEPS = 10;

    private final DishRecordManager records;
    private final FavoriteManager favorites;
    private final RatingManager ratings;
    private final AppConfigService configs;
    private final DishViewAssembler assembler;

    public DishService(DishRecordManager records, FavoriteManager favorites, RatingManager ratings,
                       AppConfigService configs, DishViewAssembler assembler) {
        this.records = records;
        this.favorites = favorites;
        this.ratings = ratings;
        this.configs = configs;
        this.assembler = assembler;
    }

    /**
     * 我的全部记录，创建时间倒序。
     *
     * @param userId 用户 id
     * @return 记录 DTO 列表
     */
    public List<DishRecordDto> list(Long userId) {
        return records.listByUser(userId).stream().map(DishRecordDto::from).toList();
    }

    /**
     * 新增记录：默认仅自己可见、非拿手好菜。
     *
     * @param userId  用户 id
     * @param request 记录内容
     * @return 完整记录 DTO（含数据库生成的 id 与创建时间）
     */
    public DishRecordDto create(Long userId, DishSaveRequest request) {
        DishRecordEntity entity = new DishRecordEntity();
        entity.setUserId(userId);
        applyInput(entity, request);
        entity.setIsPublic(Boolean.TRUE.equals(request.isPublic()));
        entity.setIsSpecialty(false);
        records.insert(entity);
        // 回读以获取数据库生成的创建时间
        return DishRecordDto.from(records.findByIdAndUser(entity.getId(), userId));
    }

    /**
     * 编辑记录：仅自己可见且非拿手好菜才可编辑；id / 创建时间 / 状态字段保持不变。
     *
     * @param userId  用户 id
     * @param id      记录 id
     * @param request 新的记录内容
     * @return 更新后的记录 DTO
     * @throws BusinessException 404 记录不存在；403 当前状态不允许编辑
     */
    public DishRecordDto update(Long userId, Long id, DishSaveRequest request) {
        DishRecordEntity target = records.findByIdAndUser(id, userId);
        if (target == null) throw new BusinessException(404, "记录不存在");
        if (Boolean.TRUE.equals(target.getIsPublic()) || Boolean.TRUE.equals(target.getIsSpecialty())) {
            throw new BusinessException(403, "仅自己可见且不是拿手好菜的记录才能编辑");
        }
        applyInput(target, request);
        records.update(target);
        return DishRecordDto.from(records.findByIdAndUser(id, userId));
    }

    /**
     * 删除记录，并清理所有指向它的收藏 / 评分。
     *
     * @param userId 用户 id
     * @param id     记录 id
     * @throws BusinessException 404 记录不存在
     */
    @Transactional
    public void delete(Long userId, Long id) {
        DishRecordEntity target = records.findByIdAndUser(id, userId);
        if (target == null) throw new BusinessException(404, "记录不存在");
        records.deleteByIdAndUser(id, userId);
        String dishId = "user-" + id;
        favorites.deleteByDishId(dishId);
        ratings.deleteByDishId(dishId);
    }

    /**
     * 展示到首页开关。
     *
     * @param userId   用户 id
     * @param id       记录 id
     * @param isPublic 是否展示到首页
     * @return 更新后的记录 DTO
     * @throws BusinessException 404 记录不存在
     */
    public DishRecordDto setPublic(Long userId, Long id, boolean isPublic) {
        int rows = records.updatePublic(id, userId, isPublic);
        if (rows == 0) throw new BusinessException(404, "记录不存在");
        return DishRecordDto.from(records.findByIdAndUser(id, userId));
    }

    /**
     * 拿手好菜开关：添加时校验数量上限（app_configs.specialty_limit，默认 3）。
     *
     * @param userId      用户 id
     * @param id          记录 id
     * @param isSpecialty 是否设为拿手好菜
     * @return 更新后的记录 DTO
     * @throws BusinessException 404 记录不存在；400 已达上限
     */
    public DishRecordDto setSpecialty(Long userId, Long id, boolean isSpecialty) {
        DishRecordEntity target = records.findByIdAndUser(id, userId);
        if (target == null) throw new BusinessException(404, "记录不存在");
        if (isSpecialty && !Boolean.TRUE.equals(target.getIsSpecialty())) {
            int limit = configs.getInt("specialty_limit", 3);
            if (records.countSpecialty(userId) >= limit) {
                throw new BusinessException(400, "拿手好菜已达上限，最多 " + limit + " 道，扩容请联系管理员");
            }
        }
        records.updateSpecialty(id, userId, isSpecialty);
        return DishRecordDto.from(records.findByIdAndUser(id, userId));
    }

    /**
     * 拿手好菜列表（视图模型，含收藏 / 我的评分），创建时间倒序。
     *
     * @param userId 用户 id
     * @return 菜品视图列表
     */
    public List<DishViewDto> specialties(Long userId) {
        String authorName = assembler.nicknameOf(userId);
        DishViewAssembler.Meta meta = assembler.loadMeta(userId);
        return records.listSpecialties(userId).stream()
                .map(record -> assembler.decorate(assembler.toUserDish(record, authorName), meta))
                .toList();
    }

    /**
     * 评分写回用户自己的记录（RatingService 调用，影响等级平均分）。
     *
     * @param userId 用户 id
     * @param id     记录 id
     * @param rating 星级（收敛到 1~5）
     */
    public void updateRating(Long userId, Long id, int rating) {
        records.updateRating(id, userId, Math.max(1, Math.min(5, rating)));
    }

    /**
     * 字段清洗：与小程序 normalize 一致（分类兜底 / 辣度评分收敛 / 媒体截断）。
     *
     * @param entity  待填充的记录实体
     * @param request 请求内容
     */
    private void applyInput(DishRecordEntity entity, DishSaveRequest request) {
        entity.setName(request.name() == null ? "" : request.name().trim());
        entity.setCategory(DishCategory.fromKey(request.category()).key());
        entity.setSpicy(SpicyLabels.clamp(request.spicy() == null ? 0 : request.spicy()));
        entity.setRating(Math.max(1, Math.min(5, request.rating() == null ? 3 : request.rating())));
        entity.setNote(request.note() == null ? "" : request.note().trim());
        entity.setImages(normalizeMedia(request.images(), MAX_IMAGES));
        entity.setSteps(normalizeMedia(request.steps(), MAX_STEPS));
        entity.setVideo(request.video() == null ? "" : request.video().trim());
    }

    /**
     * 清洗媒体路径数组：只保留非空字符串并按上限截断。
     *
     * @param values 原始路径列表
     * @param limit  数量上限
     * @return 清洗后的列表
     */
    private static List<String> normalizeMedia(List<String> values, int limit) {
        if (values == null) return new ArrayList<>();
        return values.stream()
                .filter(item -> item != null && !item.isBlank())
                .limit(limit)
                .collect(Collectors.toCollection(ArrayList::new));
    }
}