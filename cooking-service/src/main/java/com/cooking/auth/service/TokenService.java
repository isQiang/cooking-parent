package com.cooking.auth.service;

import com.cooking.base.dto.LoginResult;
import com.cooking.base.session.LoginSession;
import com.cooking.common.constant.RedisKey;
import com.cooking.dao.entity.UserEntity;
import com.cooking.rbac.service.PermissionService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * JWT 令牌服务：统一负责签发、解析与注销。
 * 密钥来自环境变量 COOKING_JWT_SECRET（生产环境必须设置为至少 32 字节的随机值）。
 * <p>
 * 令牌只保存用户身份（sub=用户 id、username、jti），角色与权限不写死在令牌里：
 * 每次请求由拦截器按用户 id 实时查询 RBAC 表，管理员改角色 / 菜单授权后即时生效。
 * 注销的令牌以 jti 写入 Redis 黑名单（TTL 为令牌剩余有效期），解析时命中即视为无效。
 */
@Service
public class TokenService {
    /** 令牌有效期：12 小时 */
    private static final Duration TTL = Duration.ofHours(12);
    /** HMAC 签名密钥字节 */
    private final byte[] jwtKey;
    /** Redis：存放已注销令牌黑名单 */
    private final StringRedisTemplate redis;
    /** 权限查询：签发时回填角色 / 权限，并确保用户有默认角色 */
    private final PermissionService permissions;

    public TokenService(StringRedisTemplate redis, PermissionService permissions) {
        String secret = System.getenv().getOrDefault("COOKING_JWT_SECRET", "change-this-secret-to-a-long-random-value");
        this.jwtKey = secret.getBytes(StandardCharsets.UTF_8);
        this.redis = redis;
        this.permissions = permissions;
    }

    /**
     * 为用户签发 12 小时有效的令牌（签发前确保用户至少拥有默认角色 ROLE_USER）。
     *
     * @param user 用户实体（需已回填 id）
     * @return 登录结果（token / 有效期 / 用户信息 / 角色 / 权限标识）
     */
    public LoginResult issue(UserEntity user) {
        permissions.ensureDefaultRole(user.getId());
        List<String> roles = permissions.roleCodesOf(user.getId());
        List<String> permissionCodes = permissions.permissionCodesOf(user.getId());
        Instant now = Instant.now();
        Instant exp = now.plus(TTL);
        var builder = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(String.valueOf(user.getId()))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp));
        if (user.getUsername() != null) builder.claim("username", user.getUsername());
        String token = builder.signWith(Keys.hmacShaKeyFor(jwtKey)).compact();
        return new LoginResult(token, Duration.between(now, exp).toSeconds(), user.getId(),
                user.getUsername(), roles, permissionCodes);
    }

    /**
     * 解析 Bearer token；签名错误 / 过期 / 已注销返回 null（不抛异常，交由拦截器决定是否拒绝）。
     * 返回的会话仅含令牌基础信息，角色 / 权限由拦截器实时查询 RBAC 表后补充。
     *
     * @param token JWT 字符串（不含 Bearer 前缀）
     * @return 登录会话；无效返回 null
     */
    public LoginSession parse(String token) {
        Claims claims = parseClaims(token);
        if (claims == null) return null;
        String jti = claims.getId();
        if (jti != null) {
            try {
                if (Boolean.TRUE.equals(redis.hasKey(RedisKey.tokenBlacklist(jti)))) return null;
            } catch (Exception e) {
                // Redis 异常时按无效令牌处理（fail-closed），避免已注销令牌被继续使用
                return null;
            }
        }
        try {
            return new LoginSession(Long.valueOf(claims.getSubject()),
                    claims.get("username", String.class),
                    claims.getExpiration().toInstant());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 注销令牌：把 jti 写入 Redis 黑名单，TTL 与令牌剩余有效期一致。
     * 令牌本身无效 / 已过期 / 缺少 jti 时静默忽略。
     *
     * @param token JWT 字符串（不含 Bearer 前缀）
     */
    public void revoke(String token) {
        Claims claims = parseClaims(token);
        if (claims == null || claims.getId() == null) return;
        try {
            long remainSeconds = Duration.between(Instant.now(), claims.getExpiration().toInstant()).toSeconds();
            if (remainSeconds > 0) {
                redis.opsForValue().set(RedisKey.tokenBlacklist(claims.getId()), "1", remainSeconds, TimeUnit.SECONDS);
            }
        } catch (Exception ignored) {
            // 注销失败不影响接口返回；令牌仍会在过期后自然失效
        }
    }

    /**
     * 校验签名并解析 JWT 载荷，失败返回 null。
     *
     * @param token JWT 字符串
     * @return 载荷；无效返回 null
     */
    private Claims parseClaims(String token) {
        if (token == null || token.isBlank()) return null;
        try {
            return Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(jwtKey))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            return null;
        }
    }
}
