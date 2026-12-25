package com.cooking.user.controller;

import com.cooking.base.session.LoginSession;
import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.base.web.RepeatSubmit;
import com.cooking.common.api.ApiResponse;
import com.cooking.user.dto.UserProfileDto;
import com.cooking.user.dto.UserStatsDto;
import com.cooking.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户接口（需登录），对齐小程序 services/user.ts 与「我的」页统计。
 */
@RestController
@RequestMapping("/api/v1/user")
@RequireLogin
public class UserController {
    @Autowired
    private UserService users;

    /**
     * 读取个人资料。
     * GET /api/v1/user/profile。
     *
     * @param session 登录会话
     * @return 资料（UserProfile 结构，joinedAt 为毫秒时间戳）
     */
    @RequirePermission("user:profile:view")
    @GetMapping("/profile")
    public ApiResponse<UserProfileDto> profile(LoginSession session) {
        return ApiResponse.ok(users.profile(session.userId()));
    }

    /**
     * 更新个人资料（字段均可选，只改传了的字段）。
     * PUT /api/v1/user/profile。
     * 昵称 ≤12 字、简介 ≤40 字；头像占位字由服务端按昵称首字重算（与小程序行为一致）。
     *
     * @param session 登录会话
     * @param request 资料补丁 { nickname?, bio?, avatarUrl?, avatarText? }
     * @return 更新后的完整资料
     */
    @RequirePermission("user:profile:update")
    @RepeatSubmit
    @PutMapping("/profile")
    public ApiResponse<UserProfileDto> updateProfile(LoginSession session, @RequestBody ProfilePatchRequest request) {
        return ApiResponse.ok(users.updateProfile(session.userId(), request.nickname(), request.bio(), request.avatarUrl()));
    }

    /**
     * 「我的」页统计：收录 / 平均分 / 常做分类 / 收藏 / 拿手 / 等级进度。
     * GET /api/v1/user/stats。
     *
     * @param session 登录会话
     * @return 统计与等级信息
     */
    @RequirePermission("user:stats:view")
    @GetMapping("/stats")
    public ApiResponse<UserStatsDto> stats(LoginSession session) {
        return ApiResponse.ok(users.stats(session.userId()));
    }

    /**
     * 资料补丁请求体（所有字段可选）。
     *
     * @param nickname   新昵称（空串 / 空白视为不改）
     * @param bio        新简介
     * @param avatarUrl  新头像 URL（空串表示恢复文字头像）
     * @param avatarText 兼容前端字段，服务端按昵称首字重算，此值被忽略
     */
    public record ProfilePatchRequest(String nickname, String bio, String avatarUrl, String avatarText) {
    }
}