package com.cooking.auth.service;

import com.cooking.base.dto.LoginResult;
import com.cooking.common.constant.RedisKey;
import com.cooking.common.exception.BusinessException;
import com.cooking.common.util.HashUtils;
import com.cooking.dao.entity.UserEntity;
import com.cooking.dao.manager.UserManager;
import com.cooking.rbac.dto.MeDto;
import com.cooking.rbac.service.PermissionService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务：短信验证码发送 / 短信登录 / 密码登录 / 注册 / 注销 / 当前用户信息。
 * 验证码哈希存 Redis（5 分钟有效、一次性），密码使用 BCrypt，令牌签发与注销委托 TokenService。
 */
@Service
public class AuthService {
    private final UserManager users;
    private final StringRedisTemplate redis;
    private final TokenService tokens;
    private final PermissionService permissions;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserManager users, StringRedisTemplate redis, TokenService tokens,
                       PermissionService permissions) {
        this.users = users;
        this.redis = redis;
        this.tokens = tokens;
        this.permissions = permissions;
    }

    /**
     * 发送短信验证码：同一手机号 60 秒内只能发一次；验证码哈希存 Redis 5 分钟。
     *
     * @param phone 手机号
     * @throws BusinessException 429 发送过于频繁
     */
    public void sendSms(String phone) {
        if (Boolean.FALSE.equals(redis.opsForValue().setIfAbsent(RedisKey.smsSend(phone), "1", 60, TimeUnit.SECONDS)))
            throw new BusinessException(429, "验证码发送过于频繁");
        String code = "%06d".formatted(random.nextInt(1_000_000));
        redis.opsForValue().set(RedisKey.sms(phone), HashUtils.sha256(code), 5, TimeUnit.MINUTES); /* 对接短信供应商时在此发送 code；禁止在生产日志输出验证码 */
    }

    /**
     * 手机号 + 验证码登录：校验成功后立即删除验证码（一次性）。
     *
     * @param phone 手机号
     * @param code  6 位验证码
     * @return 登录结果（含角色与权限标识）
     * @throws BusinessException 401 验证码错误 / 过期 / 已使用 / 用户不存在
     */
    public LoginResult smsLogin(String phone, String code) {
        String key = RedisKey.sms(phone);
        String stored = redis.opsForValue().get(key);
        if (stored == null || !stored.equals(HashUtils.sha256(code)))
            throw new BusinessException(401, "验证码错误或已过期");
        if (Boolean.FALSE.equals(redis.delete(key))) throw new BusinessException(401, "验证码已使用");
        UserEntity user = users.findByPhone(phone);
        if (user == null) throw new BusinessException(401, "用户不存在");
        return tokens.issue(user);
    }

    /**
     * 用户名 + 密码登录（BCrypt 校验）。
     *
     * @param username 用户名
     * @param password 明文密码
     * @return 登录结果（含角色与权限标识）
     * @throws BusinessException 401 用户名或密码错误
     */
    public LoginResult passwordLogin(String username, String password) {
        UserEntity user = users.findByUsername(username);
        if (user == null || user.getPasswordHash() == null || !encoder.matches(password, user.getPasswordHash()))
            throw new BusinessException(401, "用户名或密码错误");
        return tokens.issue(user);
    }

    /**
     * 注册：手机号查重后创建用户（密码 BCrypt 加密存储），并授予默认角色 ROLE_USER。
     *
     * @param phone    手机号
     * @param username 用户名
     * @param password 明文密码
     * @throws BusinessException 401 手机号已注册
     */
    public void register(String phone, String username, String password) {
        UserEntity user = users.findByPhone(phone);
        if (user != null) throw new BusinessException(401, "该手机号已注册");

        UserEntity newUser = new UserEntity();
        newUser.setPhone(phone);
        newUser.setUsername(username);
        newUser.setPasswordHash(encoder.encode(password));
        users.insert(newUser);
        permissions.ensureDefaultRole(newUser.getId());
    }

    /**
     * 注销当前令牌：把令牌 jti 写入 Redis 黑名单直至其过期。
     *
     * @param token JWT 字符串（不含 Bearer 前缀）
     */
    public void logout(String token) {
        tokens.revoke(token);
    }

    /**
     * 当前登录用户的身份、角色、权限标识与可见菜单（GET /api/v1/auth/me）。
     *
     * @param userId 用户 id
     * @return 当前用户信息
     * @throws BusinessException 401 用户不存在
     */
    public MeDto me(Long userId) {
        UserEntity user = users.findById(userId);
        if (user == null) throw new BusinessException(401, "用户不存在");
        String nickname = user.getNickname();
        if (nickname == null || nickname.isBlank()) {
            nickname = user.getUsername() == null || user.getUsername().isBlank() ? "掌勺小当家" : user.getUsername();
        }
        return new MeDto(user.getId(), user.getUsername(), nickname,
                user.getAvatarUrl() == null ? "" : user.getAvatarUrl(),
                permissions.roleCodesOf(userId),
                permissions.permissionCodesOf(userId),
                permissions.menuTreeOf(userId));
    }
}
