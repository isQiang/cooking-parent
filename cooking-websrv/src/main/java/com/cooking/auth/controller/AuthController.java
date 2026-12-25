package com.cooking.auth.controller;

import com.cooking.auth.service.AuthService;
import com.cooking.auth.service.RequestSecurityService;
import com.cooking.auth.service.WechatAuthService;
import com.cooking.base.dto.LoginResult;
import com.cooking.base.session.LoginSession;
import com.cooking.base.session.RequireLogin;
import com.cooking.base.web.RequestHeaders;
import com.cooking.common.api.ApiResponse;
import com.cooking.rbac.dto.MeDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.*;

/**
 * 认证接口：微信静默登录 / 短信验证码 / 短信登录 / 密码登录 / 注册 / 当前用户信息 / 注销。
 * 发验证码、登录、注册接口要求 X-Cooking-Timestamp / X-Cooking-Nonce / X-Cooking-Sign 签名头，
 * 由 RequestSecurityService 校验（时间窗 + 防重放 + IP 限流）；
 * me / logout 由 Authorization: Bearer 令牌保护（@RequireLogin），不需要签名头。
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;
    private final RequestSecurityService security;
    private final WechatAuthService wechatAuth;

    public AuthController(AuthService auth, RequestSecurityService security, WechatAuthService wechatAuth) {
        this.auth = auth;
        this.security = security;
        this.wechatAuth = wechatAuth;
    }

    /**
     * 发送短信验证码（同一手机号 60 秒一次，验证码 5 分钟有效）。
     * POST /api/v1/auth/sms/send。
     *
     * @param ts    请求时间戳（秒）
     * @param nonce 随机字符串（16~128 位，一次性）
     * @param sign  HMAC-SHA256 签名
     * @param req   请求体 { phone }
     * @param ip    客户端 IP（限流维度）
     * @return 空响应；429 发送过于频繁
     */
    @PostMapping("/sms/send")
    public ApiResponse<Void> send(
            @RequestHeader(RequestHeaders.TIMESTAMP) String ts,
            @RequestHeader(RequestHeaders.NONCE) String nonce,
            @RequestHeader(RequestHeaders.SIGN) String sign,
            @RequestBody @Valid SmsRequest req,
            @RequestHeader(value = "X-Forwarded-For", defaultValue = "unknown") String ip) {
        security.verify(ts, nonce, sign, "/api/v1/auth/sms/send", ip);
        auth.sendSms(req.phone());
        return ApiResponse.ok();
    }

    /**
     * 手机号 + 验证码登录。
     * POST /api/v1/auth/login/sms。
     *
     * @param ts    请求时间戳（秒）
     * @param nonce 随机字符串
     * @param sign  HMAC-SHA256 签名
     * @param req   请求体 { phone, code }
     * @param ip    客户端 IP
     * @return 登录结果 { token, expiresIn, userId, username }；401 验证码错误 / 用户不存在
     */
    @PostMapping("/login/sms")
    public ApiResponse<LoginResult> sms(
            @RequestHeader(RequestHeaders.TIMESTAMP) String ts,
            @RequestHeader(RequestHeaders.NONCE) String nonce,
            @RequestHeader(RequestHeaders.SIGN) String sign,
            @RequestBody @Valid SmsLoginRequest req,
            @RequestHeader(value = "X-Forwarded-For", defaultValue = "unknown") String ip) {
        security.verify(ts, nonce, sign, "/api/v1/auth/login/sms", ip);
        return ApiResponse.ok(auth.smsLogin(req.phone(), req.code()));
    }

    /**
     * 用户名 + 密码登录。
     * POST /api/v1/auth/login/password。
     *
     * @param ts    请求时间戳（秒）
     * @param nonce 随机字符串
     * @param sign  HMAC-SHA256 签名
     * @param req   请求体 { username, password }
     * @param ip    客户端 IP
     * @return 登录结果；401 用户名或密码错误
     */
    @PostMapping("/login/password")
    public ApiResponse<LoginResult> password(
            @RequestHeader(RequestHeaders.TIMESTAMP) String ts,
            @RequestHeader(RequestHeaders.NONCE) String nonce,
            @RequestHeader(RequestHeaders.SIGN) String sign,
            @RequestBody @Valid PasswordRequest req,
            @RequestHeader(value = "X-Forwarded-For", defaultValue = "unknown") String ip) {
        security.verify(ts, nonce, sign, "/api/v1/auth/login/password", ip);
        return ApiResponse.ok(auth.passwordLogin(req.username(), req.password()));
    }

    /**
     * 注册（手机号 + 用户名 + 密码）。
     * POST /api/v1/auth/register。
     *
     * @param ts    请求时间戳（秒）
     * @param nonce 随机字符串
     * @param sign  HMAC-SHA256 签名
     * @param req   请求体 { phone, username, password }
     * @param ip    客户端 IP
     * @return 空响应；401 手机号已注册
     */
    @PostMapping("/register")
    public ApiResponse<Void> register(
            @RequestHeader(RequestHeaders.TIMESTAMP) String ts,
            @RequestHeader(RequestHeaders.NONCE) String nonce,
            @RequestHeader(RequestHeaders.SIGN) String sign,
            @RequestBody @Valid RegisterRequest req,
            @RequestHeader(value = "X-Forwarded-For", defaultValue = "unknown") String ip) {
        security.verify(ts, nonce, sign, "/api/v1/auth/register", ip);
        auth.register(req.phone(), req.username(), req.password());
        return ApiResponse.ok();
    }

    /**
     * 微信小程序静默登录：wx.login 的 code 换取令牌（首次登录自动注册并授予默认角色 ROLE_USER）。
     * POST /api/v1/auth/login/wechat。
     * 未配置小程序凭据时，本地默认启用模拟登录（见 cooking.wechat.mock-enabled）；
     * 配置了 COOKING_WX_APPID / COOKING_WX_SECRET 后走真实 code2session。
     *
     * @param ts    请求时间戳（秒）
     * @param nonce 随机字符串
     * @param sign  HMAC-SHA256 签名
     * @param req   请求体 { code }
     * @param ip    客户端 IP
     * @return 登录结果（token / 有效期 / 用户信息 / 角色 / 权限标识）；401 code 无效；500 未配置微信凭据或微信服务异常
     */
    @PostMapping("/login/wechat")
    public ApiResponse<LoginResult> wechat(
            @RequestHeader(RequestHeaders.TIMESTAMP) String ts,
            @RequestHeader(RequestHeaders.NONCE) String nonce,
            @RequestHeader(RequestHeaders.SIGN) String sign,
            @RequestBody @Valid WechatLoginRequest req,
            @RequestHeader(value = "X-Forwarded-For", defaultValue = "unknown") String ip) {
        security.verify(ts, nonce, sign, "/api/v1/auth/login/wechat", ip);
        return ApiResponse.ok(wechatAuth.login(req.code()));
    }

    /**
     * 当前登录用户信息：基础资料 + 角色编码 + 权限标识 + 可见菜单树（小程序 / 管理端权限渲染用）。
     * GET /api/v1/auth/me，需登录（Authorization: Bearer）。
     *
     * @param session 登录会话
     * @return 当前用户信息
     */
    @GetMapping("/me")
    @RequireLogin
    public ApiResponse<MeDto> me(LoginSession session) {
        return ApiResponse.ok(auth.me(session.userId()));
    }

    /**
     * 注销当前令牌：把令牌 jti 写入 Redis 黑名单（TTL 至令牌过期），之后携带该令牌请求一律 401。
     * POST /api/v1/auth/logout，需登录。
     *
     * @param authorization 请求头 Authorization: Bearer &lt;token&gt;
     * @return 空响应
     */
    @PostMapping("/logout")
    @RequireLogin
    public ApiResponse<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            auth.logout(authorization.substring(7).trim());
        }
        return ApiResponse.ok();
    }

    /**
     * 发送验证码请求体。
     *
     * @param phone 手机号（11 位，1 开头）
     */
    public record SmsRequest(@NotBlank @Pattern(regexp = "^1\\d{10}$") String phone) {}

    /**
     * 短信登录请求体。
     *
     * @param phone 手机号
     * @param code  6 位数字验证码
     */
    public record SmsLoginRequest(@NotBlank @Pattern(regexp = "^1\\d{10}$") String phone,
                                   @NotBlank @Pattern(regexp = "^\\d{6}$") String code) {}

    /**
     * 密码登录请求体。
     *
     * @param username 用户名
     * @param password 密码
     */
    public record PasswordRequest(@NotBlank String username, @NotBlank String password) {}

    /**
     * 注册请求体。
     *
     * @param phone    手机号
     * @param username 用户名
     * @param password 密码
     */
    public record RegisterRequest(@NotBlank @Pattern(regexp = "^1\\d{10}$") String phone,
                                   @NotBlank String username, @NotBlank String password) {}

    /**
     * 微信登录请求体。
     *
     * @param code wx.login 获取的临时登录凭证
     */
    public record WechatLoginRequest(@NotBlank String code) {}
}