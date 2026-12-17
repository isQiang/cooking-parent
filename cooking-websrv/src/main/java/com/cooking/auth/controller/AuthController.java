package com.cooking.auth.controller;

import com.cooking.auth.service.AuthService;
import com.cooking.auth.service.RequestSecurityService;
import com.cooking.base.dto.LoginResult;
import com.cooking.base.web.RequestHeaders;
import com.cooking.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;
    private final RequestSecurityService security;

    public AuthController(AuthService auth, RequestSecurityService security) {
        this.auth = auth;
        this.security = security;
    }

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

    @PostMapping("/register")
    public ApiResponse<Void> register(
            @RequestHeader(RequestHeaders.TIMESTAMP) String ts,
            @RequestHeader(RequestHeaders.NONCE) String nonce,
            @RequestHeader(RequestHeaders.SIGN) String sign,
            @RequestBody @Valid RegisterRequest req,
            @RequestHeader(value = "X-Forwarded-For", defaultValue = "unknown") String ip) {
        security.verify(ts, nonce, sign, "/api/v1/auth/register", ip);
        auth.register(req.username(), req.phone(), req.password());
        return ApiResponse.ok();
    }

    public record SmsRequest(@NotBlank @Pattern(regexp = "^1\\d{10}$") String phone) {}
    public record SmsLoginRequest(@NotBlank @Pattern(regexp = "^1\\d{10}$") String phone,
                                   @NotBlank @Pattern(regexp = "^\\d{6}$") String code) {}
    public record PasswordRequest(@NotBlank String username, @NotBlank String password) {}
    public record RegisterRequest(@NotBlank @Pattern(regexp = "^1\\d{10}$") String phone,
                                   @NotBlank String username, @NotBlank String password) {}
}
