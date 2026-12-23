package com.cooking.system.health;

import com.cooking.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 应用健康检查接口（公开，无需登录），供小程序 / 运维探活使用。
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {
    /**
     * 应用检查。
     * GET /api/v1/health。
     *
     * @return { status: "UP" }
     */
    @GetMapping
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.ok(Map.of("status", "UP"));
    }
}