package com.cooking.dao.mapper;

import com.cooking.dao.entity.FeedbackEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 使用意见表 Mapper，SQL 见 resources/mapper/FeedbackMapper.xml。
 */
@Mapper
public interface FeedbackMapper {
    /**
     * 用户意见列表，提交时间倒序。
     *
     * @param userId 用户 id
     * @return 意见列表
     */
    List<FeedbackEntity> listByUser(@Param("userId") Long userId);

    /**
     * 按 id 查意见（新增后回读创建时间用）。
     *
     * @param id 意见 id
     * @return 意见实体，不存在返回 null
     */
    FeedbackEntity findById(@Param("id") Long id);

    /**
     * 插入意见，回填自增 id。
     *
     * @param entity 意见实体
     * @return 影响行数
     */
    int insert(FeedbackEntity entity);
}