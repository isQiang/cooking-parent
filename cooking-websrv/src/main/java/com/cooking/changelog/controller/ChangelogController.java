package com.cooking.changelog.controller;

import com.cooking.changelog.dto.ChangelogDto;
import com.cooking.changelog.service.ChangelogService;
import com.cooking.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 版本更新内容接口（公开，无需登录），对齐小程序 models/changelog.ts 的 CHANGELOG。
 */
@RestController
@RequestMapping("/api/v1/changelog")
public class ChangelogController {
    private final ChangelogService changelogs;

    public ChangelogController(ChangelogService changelogs) {
        this.changelogs = changelogs;
    }

    /**
     * 版本更新列表（新版本在前）。
     * GET /api/v1/changelog。
     *
     * @return 版本更新列表（ChangelogEntry[] 结构）
     */
    @GetMapping
    public ApiResponse<List<ChangelogDto>> list() {
        return ApiResponse.ok(changelogs.list());
    }
}