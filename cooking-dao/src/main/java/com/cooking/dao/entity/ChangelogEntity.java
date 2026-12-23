package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 版本更新内容实体，对应表 changelogs。
 */
@Data
public class ChangelogEntity {
    /** 记录 id（自增主键） */
    private Long id;
    /** 版本号，如 v1.1.0（唯一） */
    private String version;
    /** 发布日期 */
    private LocalDate releaseDate;
    /** 版本主题，如「翻牌点菜 & 拿手好菜」 */
    private String title;
    /** 更新条目（JSON 字符串数组） */
    private List<String> items;
    /** 排序（越小越新） */
    private Integer sortOrder;
    /** 状态：1 启用 / 0 停用 */
    private Integer status;
    /** 创建时间 */
    private LocalDateTime createdAt;
}