package com.cooking.dao.mapper;

import com.cooking.dao.entity.DishRecordEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 做菜记录表 Mapper，SQL 见 resources/mapper/DishRecordMapper.xml。
 * 所有查询 / 更新都带 user_id 条件，保证只能操作本人记录。
 */
@Mapper
public interface DishRecordMapper {
    /**
     * 用户全部记录，创建时间倒序。
     *
     * @param userId 用户 id
     * @return 记录列表
     */
    List<DishRecordEntity> listByUser(@Param("userId") Long userId);

    /**
     * 用户已展示到首页的记录，创建时间倒序（首页列表 / 等级统计用）。
     *
     * @param userId 用户 id
     * @return 公开记录列表
     */
    List<DishRecordEntity> listPublicByUser(@Param("userId") Long userId);

    /**
     * 用户的拿手好菜，创建时间倒序。
     *
     * @param userId 用户 id
     * @return 拿手好菜列表
     */
    List<DishRecordEntity> listSpecialties(@Param("userId") Long userId);

    /**
     * 按 id + 用户查单条记录。
     *
     * @param id     记录 id
     * @param userId 用户 id
     * @return 记录实体，不存在返回 null
     */
    DishRecordEntity findByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 插入记录，回填自增 id（创建时间走数据库默认值）。
     *
     * @param entity 记录实体
     * @return 影响行数
     */
    int insert(DishRecordEntity entity);

    /**
     * 编辑内容字段（菜名 / 分类 / 辣度 / 评分 / 心得 / 媒体），不改动展示与拿手状态。
     *
     * @param entity 记录实体（含 id 与 userId）
     * @return 影响行数
     */
    int update(DishRecordEntity entity);

    /**
     * 删除本人记录。
     *
     * @param id     记录 id
     * @param userId 用户 id
     * @return 影响行数
     */
    int deleteByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 更新「展示到首页」开关。
     *
     * @param id       记录 id
     * @param userId   用户 id
     * @param isPublic 是否展示到首页
     * @return 影响行数（0 表示记录不存在）
     */
    int updatePublic(@Param("id") Long id, @Param("userId") Long userId, @Param("isPublic") boolean isPublic);

    /**
     * 更新「拿手好菜」开关。
     *
     * @param id          记录 id
     * @param userId      用户 id
     * @param isSpecialty 是否拿手好菜
     * @return 影响行数
     */
    int updateSpecialty(@Param("id") Long id, @Param("userId") Long userId, @Param("isSpecialty") boolean isSpecialty);

    /**
     * 更新记录评分（给本人菜品打分时写回）。
     *
     * @param id     记录 id
     * @param userId 用户 id
     * @param rating 星级 1~5
     * @return 影响行数
     */
    int updateRating(@Param("id") Long id, @Param("userId") Long userId, @Param("rating") int rating);

    /**
     * 统计用户拿手好菜数量（上限校验用）。
     *
     * @param userId 用户 id
     * @return 拿手好菜数量
     */
    int countSpecialty(@Param("userId") Long userId);
}