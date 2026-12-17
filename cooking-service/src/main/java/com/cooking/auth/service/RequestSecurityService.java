package com.cooking.auth.service;

import com.cooking.common.constant.RedisKey;
import com.cooking.common.exception.BusinessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

@Service
public class RequestSecurityService {
    private final StringRedisTemplate redis;
    private final byte[] secret;

    public RequestSecurityService(StringRedisTemplate redis) {
        this.redis = redis;
        this.secret = System.getenv().getOrDefault("COOKING_REQUEST_SECRET", "change-this-request-secret").getBytes(StandardCharsets.UTF_8);
    }

    public void verify(String timestamp, String nonce, String signature, String path, String ip) {
        try {
            long ts = Long.parseLong(timestamp);
            if (Math.abs(Instant.now().getEpochSecond() - ts) > 300) throw new BusinessException(400, "请求已过期");
            if (nonce == null || nonce.length() < 16 || nonce.length() > 128)
                throw new BusinessException(400, "nonce 不合法");
            String canonical = timestamp + "\n" + nonce + "\n" + path;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
            if (!constantTime(expected, signature)) throw new BusinessException(401, "请求签名无效");
            if (Boolean.FALSE.equals(redis.opsForValue().setIfAbsent(RedisKey.nonce(nonce), "1", 5, TimeUnit.MINUTES)))
                throw new BusinessException(401, "请求已重放");
            String limit = RedisKey.loginLimit(ip);
            Long count = redis.opsForValue().increment(limit);
            if (count != null && count == 1) redis.expire(limit, 1, TimeUnit.MINUTES);
            if (count != null && count > 10) throw new BusinessException(429, "登录请求过于频繁");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(400, "请求签名无效");
        }
    }

    private boolean constantTime(String a, String b) {
        if (b == null || a.length() != b.length()) return false;
        int n = 0;
        for (int i = 0; i < a.length(); i++) n |= a.charAt(i) ^ b.charAt(i);
        return n == 0;
    }
}
