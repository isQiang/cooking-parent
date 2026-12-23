package com.cooking.changelog.dto;

import com.cooking.dao.entity.ChangelogEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * 版本更新 DTO，对齐小程序 models/changelog.ts 的 ChangelogEntry。
 *
 * @param version 版本号，如 v1.1.0
 * @param date    发布日期（yyyy-MM-dd）
 * @param title   版本主题
 * @param items   更新条目列表
 */
public record ChangelogDto(String version, String date, String title, List<String> items) {

    /**
     * 实体 → DTO。
     *
     * @param entity 版本更新实体
     * @return 版本更新 DTO
     */
    public static ChangelogDto from(ChangelogEntity entity) {
        return new ChangelogDto(entity.getVersion(),
                entity.getReleaseDate() == null ? "" : entity.getReleaseDate().toString(),
                entity.getTitle(),
                entity.getItems() == null ? new ArrayList<>() : entity.getItems());
    }
}