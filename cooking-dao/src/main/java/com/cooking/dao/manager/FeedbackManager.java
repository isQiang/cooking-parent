package com.cooking.dao.manager;

import com.cooking.dao.entity.FeedbackEntity;
import com.cooking.dao.mapper.FeedbackMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 使用意见数据访问管理器。
 */
@Component
public class FeedbackManager {
    private final FeedbackMapper mapper;

    public FeedbackManager(FeedbackMapper mapper) {
        this.mapper = mapper;
    }

    /** 用户意见列表，提交时间倒序 */
    public List<FeedbackEntity> listByUser(Long userId) {
        return mapper.listByUser(userId);
    }

    /** 按 id 查意见，不存在返回 null */
    public FeedbackEntity findById(Long id) {
        return mapper.findById(id);
    }

    /** 插入意见并回填自增 id，返回影响行数 */
    public int insert(FeedbackEntity entity) {
        return mapper.insert(entity);
    }
}