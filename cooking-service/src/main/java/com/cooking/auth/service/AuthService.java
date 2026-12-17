package com.cooking.auth.service;

import com.cooking.base.dto.LoginResult;
import com.cooking.common.constant.RedisKey;
import com.cooking.common.exception.BusinessException;
import com.cooking.common.util.HashUtils;
import com.cooking.dao.entity.UserEntity;
import com.cooking.dao.manager.UserManager;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.TimeUnit;

@Service
public class AuthService {
    private final UserManager users;
    private final StringRedisTemplate redis;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();
    private final byte[] jwtKey;

    public AuthService(UserManager users, StringRedisTemplate redis) {
        this.users = users;
        this.redis = redis;
        String secret = System.getenv().getOrDefault("COOKING_JWT_SECRET", "change-this-secret-to-a-long-random-value");
        jwtKey = secret.getBytes(StandardCharsets.UTF_8);
    }

    public void sendSms(String phone) {
        if (Boolean.FALSE.equals(redis.opsForValue().setIfAbsent(RedisKey.smsSend(phone), "1", 60, TimeUnit.SECONDS)))
            throw new BusinessException(429, "验证码发送过于频繁");
        String code = "%06d".formatted(random.nextInt(1_000_000));
        redis.opsForValue().set(RedisKey.sms(phone), HashUtils.sha256(code), 5, TimeUnit.MINUTES); /* 对接短信供应商时在此发送 code；禁止在生产日志输出验证码 */
    }

    public LoginResult smsLogin(String phone, String code) {
        String key = RedisKey.sms(phone);
        String stored = redis.opsForValue().get(key);
        if (stored == null || !stored.equals(HashUtils.sha256(code)))
            throw new BusinessException(401, "验证码错误或已过期");
        if (Boolean.FALSE.equals(redis.delete(key))) throw new BusinessException(401, "验证码已使用");
        UserEntity user = users.findByPhone(phone);
        if (user == null) throw new BusinessException(401, "用户不存在");
        return token(user);
    }

    public LoginResult passwordLogin(String username, String password) {
        UserEntity user = users.findByUsername(username);
        if (user == null || user.getPasswordHash() == null || !encoder.matches(password, user.getPasswordHash()))
            throw new BusinessException(401, "用户名或密码错误");
        
        // Update password hash
        users.updatePassword(user.getId(), encoder.encode(password));
        return token(user);
    }

    public void register(String phone, String username, String password) {
        UserEntity user = users.findByPhone(phone);
        if (user != null) throw new BusinessException(401, "该手机号已注册");
        
        UserEntity newUser = new UserEntity();
        newUser.setPhone(phone);
        newUser.setUsername(username);
        newUser.setPasswordHash(encoder.encode(password));
        users.insert(newUser);
    }

    private LoginResult token(UserEntity u) {
        Instant now = Instant.now(), exp = now.plus(Duration.ofHours(12));
        String token = Jwts.builder().subject(String.valueOf(u.getId())).claim("username", u.getUsername()).issuedAt(Date.from(now)).expiration(Date.from(exp)).signWith(Keys.hmacShaKeyFor(jwtKey)).compact();
        return new LoginResult(token, Duration.between(now, exp).toSeconds(), u.getId(), u.getUsername());
    }
}
