package com.cooking.feedback.service;

import com.cooking.common.exception.BusinessException;
import com.cooking.dao.entity.FeedbackEntity;
import com.cooking.dao.manager.FeedbackManager;
import com.cooking.feedback.dto.FeedbackDto;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 使用意见服务，对齐小程序 services/feedback.ts：
 * 我的意见列表（倒序）+ 新增意见（非空、最长 200 字，默认未采纳）。
 */
@Service
public class FeedbackService {
    /** 意见内容最大字数 */
    public static final int MAX_LENGTH = 200;

    private final FeedbackManager feedbacks;

    public FeedbackService(FeedbackManager feedbacks) {
        this.feedbacks = feedbacks;
    }

    /**
     * 我的意见列表，提交时间倒序。
     *
     * @param userId 用户 id
     * @return 意见 DTO 列表
     */
    public List<FeedbackDto> list(Long userId) {
        return feedbacks.listByUser(userId).stream().map(FeedbackDto::from).toList();
    }

    /**
     * 新增意见（默认未采纳，采纳状态由管理员更新）。
     *
     * @param userId  用户 id
     * @param content 意见内容
     * @return 新增的意见 DTO（含数据库生成的 id 与创建时间）
     * @throws BusinessException 400 内容为空 / 超过 200 字
     */
    public FeedbackDto create(Long userId, String content) {
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) throw new BusinessException(400, "先写点意见再提交吧～");
        if (text.length() > MAX_LENGTH) throw new BusinessException(400, "意见最多 " + MAX_LENGTH + " 个字");

        FeedbackEntity entity = new FeedbackEntity();
        entity.setUserId(userId);
        entity.setContent(text);
        entity.setAdopted(false);
        feedbacks.insert(entity);
        // 回读以获取数据库生成的创建时间
        FeedbackEntity saved = feedbacks.findById(entity.getId());
        return FeedbackDto.from(saved == null ? entity : saved);
    }
}