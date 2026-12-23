package com.cooking.home.controller;

import com.cooking.base.session.LoginSession;
import com.cooking.common.api.ApiResponse;
import com.cooking.home.dto.BannerDto;
import com.cooking.home.dto.DishViewDto;
import com.cooking.home.dto.HomeDishPageDto;
import com.cooking.home.service.HomeService;
import com.cooking.recommend.dto.RecommendDishDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 首页接口（可选登录：匿名返回平台数据，登录后返回个性化数据）。
 * 对齐小程序 services/banner.ts、services/feed.ts 与 pages/index 的翻牌推荐。
 */
@RestController
@RequestMapping("/api/v1/home")
public class HomeController {
    private final HomeService home;

    public HomeController(HomeService home) {
        this.home = home;
    }

    /**
     * 轮播图列表。
     * GET /api/v1/home/banners，无需登录。
     *
     * @return 轮播图列表（BannerItem[] 结构）
     */
    @GetMapping("/banners")
    public ApiResponse<List<BannerDto>> banners() {
        return ApiResponse.ok(home.banners());
    }

    /**
     * 小公告栏。
     * GET /api/v1/home/announcements，无需登录。
     *
     * @return 公告文案列表（按运营排序）
     */
    @GetMapping("/announcements")
    public ApiResponse<List<String>> announcements() {
        return ApiResponse.ok(home.announcements());
    }

    /**
     * 翻牌「今天吃什么」：3 道推荐菜。
     * GET /api/v1/home/flip-dishes，可选登录（登录后按评分 / 收藏口味画像推荐）。
     *
     * @param session 登录会话，匿名为 null
     * @return 3 道推荐菜谱
     */
    @GetMapping("/flip-dishes")
    public ApiResponse<List<RecommendDishDto>> flipDishes(LoginSession session) {
        return ApiResponse.ok(home.flipDishes(userId(session)));
    }

    /**
     * 首页小炒列表：平台推荐 + 我的公开记录，筛选 + 评分降序 + 分页。
     * GET /api/v1/home/dishes，可选登录。
     *
     * @param keyword  菜名模糊关键词（可空）
     * @param category 荤素筛选：meat / veg / egg / other / all（可空）
     * @param spicy    辣度筛选：0~3 / all（可空）
     * @param flavor   口味筛选：home / sweet_sour / sour_spicy / mala / garlic / light / sauce / all（可空）
     * @param page     页码，从 1 开始（可空默认 1，越界自动收敛）
     * @param pageSize 每页数量（可空默认 10，上限 50）
     * @param session  登录会话，匿名为 null
     * @return 分页结果 { list, total, page, pageSize, totalPages }
     */
    @GetMapping("/dishes")
    public ApiResponse<HomeDishPageDto> dishes(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String spicy,
            @RequestParam(required = false) String flavor,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            LoginSession session) {
        return ApiResponse.ok(home.feed(keyword, category, spicy, flavor, page, pageSize, userId(session)));
    }

    /**
     * 菜品详情（统一 id：官方 rec-xxx / 用户 user-{记录id}）。
     * GET /api/v1/home/dishes/{id}，可选登录（登录后可查看自己的非公开记录）。
     *
     * @param id      统一菜品 id
     * @param session 登录会话，匿名为 null
     * @return 菜品视图；不存在时 data 为 null（前端展示空状态）
     */
    @GetMapping("/dishes/{id}")
    public ApiResponse<DishViewDto> dishDetail(@PathVariable("id") String id, LoginSession session) {
        return ApiResponse.ok(home.detail(id, userId(session)));
    }

    /**
     * 从会话取用户 id（匿名返回 null）。
     *
     * @param session 登录会话
     * @return 用户 id 或 null
     */
    private static Long userId(LoginSession session) {
        return session == null ? null : session.userId();
    }
}