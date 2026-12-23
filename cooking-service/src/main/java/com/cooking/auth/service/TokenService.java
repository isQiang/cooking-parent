package com.cooking.auth.service;

import com.cooking.base.dto.LoginResult;
import com.cooking.base.session.LoginSession;
import com.cooking.dao.entity.UserEntity;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * JWT 令牌服务：统一负责签发与解析。
 * 密钥来自环境变量 COOKING_JWT_SECRET（生产环境必须设置为至少 32 字节的随机值）。
 */
@Service
public class TokenService {
    /** 令牌有效期：12 小时 */
    private static final Duration TTL = Duration.ofHours(12);
    /** HMAC 签名密钥字节 */
    private final byte[] jwtKey;

    public TokenService() {
        String secret = System.getenv().getOrDefault("COOKING_JWT_SECRET", "change-this-secret-to-a-long-random-value");
        jwtKey = secret.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 为用户签发 12 小时有效的令牌。
     *
     * @param user 用户实体（需已回填 id）
     * @return 登录结果（token / 有效期 / 用户信息）
     */
    public LoginResult issue(UserEntity user) {
        Instant now = Instant.now();
        Instant exp = now.plus(TTL);
        String token = Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(Keys.hmacShaKeyFor(jwtKey))
                .compact();
        return new LoginResult(token, Duration.between(now, exp).toSeconds(), user.getId(), user.getUsername());
    }

    /**
     * 解析 Bearer token；无效 / 过期返回 null（不抛异常，交由拦截器决定是否拒绝）。
     *
     * @param token JWT 字符串（不含 Bearer 前缀）
     * @return 登录会话；解析失败返回 null
     */
    public LoginSession parse(String token) {
        if (token == null || token.isBlank()) return null;
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(jwtKey))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return new LoginSession(Long.valueOf(claims.getSubject()),
                    claims.get("username", String.class),
                    claims.getExpiration().toInstant());
        } catch (Exception e) {
            return null;
        }
    }
}