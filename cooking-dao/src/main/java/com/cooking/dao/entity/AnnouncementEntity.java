package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 首页小公告栏实体，对应表 announcements。
 */
@Data
public class AnnouncementEntity {
    /** 公告 id（自增主键） */
    private Long id;
    /** 公告内容 */
    private String content;
    /** 排序（越小越靠前） */
    private Integer sortOrder;
    /** 状态：1 启用 / 0 停用 */
    private Integer status;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 最近更新时间 */
    private LocalDateTime updatedAt;
}