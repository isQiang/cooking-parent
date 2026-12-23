package com.cooking.dao.manager;

import com.cooking.dao.entity.DishRecordEntity;
import com.cooking.dao.mapper.DishRecordMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 做菜记录数据访问管理器。
 */
@Component
public class DishRecordManager {
    private final DishRecordMapper mapper;

    public DishRecordManager(DishRecordMapper mapper) {
        this.mapper = mapper;
    }

    /** 用户全部记录，创建时间倒序 */
    public List<DishRecordEntity> listByUser(Long userId) {
        return mapper.listByUser(userId);
    }

    /** 用户已展示到首页的记录，创建时间倒序 */
    public List<DishRecordEntity> listPublicByUser(Long userId) {
        return mapper.listPublicByUser(userId);
    }

    /** 用户的拿手好菜，创建时间倒序 */
    public List<DishRecordEntity> listSpecialties(Long userId) {
        return mapper.listSpecialties(userId);
    }

    /** 按 id + 用户查单条记录，不存在返回 null */
    public DishRecordEntity findByIdAndUser(Long id, Long userId) {
        return mapper.findByIdAndUser(id, userId);
    }

    /** 插入记录并回填自增 id，返回影响行数 */
    public int insert(DishRecordEntity entity) {
        return mapper.insert(entity);
    }

    /** 编辑内容字段（不改动展示 / 拿手状态），返回影响行数 */
    public int update(DishRecordEntity entity) {
        return mapper.update(entity);
    }

    /** 删除本人记录，返回影响行数 */
    public int deleteByIdAndUser(Long id, Long userId) {
        return mapper.deleteByIdAndUser(id, userId);
    }

    /** 更新「展示到首页」开关，返回影响行数（0 表示记录不存在） */
    public int updatePublic(Long id, Long userId, boolean isPublic) {
        return mapper.updatePublic(id, userId, isPublic);
    }

    /** 更新「拿手好菜」开关，返回影响行数 */
    public int updateSpecialty(Long id, Long userId, boolean isSpecialty) {
        return mapper.updateSpecialty(id, userId, isSpecialty);
    }

    /** 更新记录评分（1~5 星），返回影响行数 */
    public int updateRating(Long id, Long userId, int rating) {
        return mapper.updateRating(id, userId, rating);
    }

    /** 统计用户拿手好菜数量 */
    public int countSpecialty(Long userId) {
        return mapper.countSpecialty(userId);
    }
}