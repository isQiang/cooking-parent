package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 使用意见实体，对应表 feedbacks。
 */
@Data
public class FeedbackEntity {
    /** 意见 id（自增主键，接口侧转字符串下发） */
    private Long id;
    /** 提交用户 id */
    private Long userId;
    /** 意见内容（最长 200 字） */
    private String content;
    /** 是否已采纳（由管理员更新，新增默认 false） */
    private Boolean adopted;
    /** 提交时间 */
    private LocalDateTime createdAt;
    /** 最近更新时间 */
    private LocalDateTime updatedAt;
}