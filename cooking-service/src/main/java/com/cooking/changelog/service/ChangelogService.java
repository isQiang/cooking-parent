package com.cooking.changelog.service;

import com.cooking.changelog.dto.ChangelogDto;
import com.cooking.dao.manager.ChangelogManager;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 版本更新内容服务，对齐小程序 models/changelog.ts 的 CHANGELOG（新版本在前）。
 */
@Service
public class ChangelogService {
    private final ChangelogManager changelogs;

    public ChangelogService(ChangelogManager changelogs) {
        this.changelogs = changelogs;
    }

    /**
     * 版本更新列表（启用中，新版本在前）。
     *
     * @return 版本更新 DTO 列表
     */
    public List<ChangelogDto> list() {
        return changelogs.listEnabled().stream().map(ChangelogDto::from).toList();
    }
}