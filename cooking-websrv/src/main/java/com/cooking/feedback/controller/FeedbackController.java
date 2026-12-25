package com.cooking.feedback.controller;

import com.cooking.base.session.LoginSession;
import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.base.web.RepeatSubmit;
import com.cooking.common.api.ApiResponse;
import com.cooking.feedback.dto.FeedbackDto;
import com.cooking.feedback.service.FeedbackService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 使用意见接口（需登录），对齐小程序 services/feedback.ts。
 */
@RestController
@RequestMapping("/api/v1/feedback")
@RequireLogin
public class FeedbackController {
    @Autowired
    private FeedbackService feedbacks;

    /**
     * 我的意见列表（最新在前，含 adopted 标志）。
     * GET /api/v1/feedback。
     *
     * @param session 登录会话
     * @return 意见列表（FeedbackItem[] 结构）
     */
    @RequirePermission("feedback:list")
    @GetMapping
    public ApiResponse<List<FeedbackDto>> list(LoginSession session) {
        return ApiResponse.ok(feedbacks.list(session.userId()));
    }

    /**
     * 提交意见（非空、最长 200 字，默认未采纳）。
     * POST /api/v1/feedback。
     *
     * @param session 登录会话
     * @param request 请求体 { content }
     * @return 新增的意见（含 id 与提交时间）
     */
    @RequirePermission("feedback:create")
    @RepeatSubmit
    @PostMapping
    public ApiResponse<FeedbackDto> create(LoginSession session, @Valid @RequestBody FeedbackRequest request) {
        return ApiResponse.ok(feedbacks.create(session.userId(), request.content()));
    }

    /**
     * 意见提交请求体。
     *
     * @param content 意见内容（必填，最长 200 字）
     */
    public record FeedbackRequest(@NotBlank(message = "先写点意见再提交吧～")
                                  @Size(max = 200, message = "意见最多 200 个字") String content) {
    }
}