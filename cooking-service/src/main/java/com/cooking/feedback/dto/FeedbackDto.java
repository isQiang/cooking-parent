package com.cooking.feedback.dto;

import com.cooking.common.util.TimeUtils;
import com.cooking.dao.entity.FeedbackEntity;

/**
 * 使用意见 DTO，对齐小程序 services/feedback.ts 的 FeedbackItem。
 *
 * @param id        意见 id（字符串形式）
 * @param content   意见内容
 * @param createdAt 提交时间（毫秒时间戳）
 * @param adopted   是否已被采纳
 */
public record FeedbackDto(String id, String content, long createdAt, boolean adopted) {

    /**
     * 实体 → DTO。
     *
     * @param entity 意见实体
     * @return 意见 DTO
     */
    public static FeedbackDto from(FeedbackEntity entity) {
        return new FeedbackDto(String.valueOf(entity.getId()), entity.getContent(),
                TimeUtils.toMillis(entity.getCreatedAt()), Boolean.TRUE.equals(entity.getAdopted()));
    }
}