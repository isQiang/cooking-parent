package com.cooking.auth.controller;

import com.cooking.auth.service.AuthService;
import com.cooking.auth.service.RequestSecurityService;
import com.cooking.auth.service.WechatAuthService;
import com.cooking.base.dto.LoginResult;
import com.cooking.base.web.RequestHeaders;
import com.cooking.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.*;

/**
 * 认证接口：短信验证码 / 短信登录 / 密码登录 / 注册 / 微信登录。
 * 所有接口都要求 X-Cooking-Timestamp / X-Cooking-Nonce / X-Cooking-Sign 签名头，
 * 由 RequestSecurityService 校验（时间窗 + 防重放 + IP 限流）。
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
     * 微信小程序登录：wx.login 的 code 换取令牌（首次登录自动注册）。
     * POST /api/v1/auth/login/wechat。
     *
     * @param ts    请求时间戳（秒）
     * @param nonce 随机字符串
     * @param sign  HMAC-SHA256 签名
     * @param req   请求体 { code }
     * @param ip    客户端 IP
     * @return 登录结果；401 code 无效；500 服务端未配置微信 appid / secret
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