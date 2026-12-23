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

/**
 * 认证接口请求安全校验：时间窗 + HMAC-SHA256 签名 + nonce 防重放 + IP 限流。
 * 签名密钥来自环境变量 COOKING_REQUEST_SECRET（生产环境必须设置）。
 */
@Service
public class RequestSecurityService {
    private final StringRedisTemplate redis;
    /** HMAC 签名密钥字节 */
    private final byte[] secret;

    public RequestSecurityService(StringRedisTemplate redis) {
        this.redis = redis;
        this.secret = System.getenv().getOrDefault("COOKING_REQUEST_SECRET", "change-this-request-secret").getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 校验认证请求的合法性，任一环节不通过即抛业务异常：
     * 时间戳 ±5 分钟 → nonce 长度 16~128 → 签名比对（常量时间）→ nonce 一次性 → 同 IP 每分钟 ≤10 次。
     *
     * @param timestamp 请求时间戳（秒级字符串）
     * @param nonce     随机字符串
     * @param signature 请求签名（十六进制）
     * @param path      请求路径（参与签名）
     * @param ip        客户端 IP（限流维度）
     * @throws BusinessException 400 过期 / nonce 不合法；401 签名无效 / 重放；429 限流
     */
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

    /**
     * 常量时间字符串比较，防止计时攻击。
     *
     * @param a 期望值
     * @param b 实际值
     * @return 是否相等
     */
    private boolean constantTime(String a, String b) {
        if (b == null || a.length() != b.length()) return false;
        int n = 0;
        for (int i = 0; i < a.length(); i++) n |= a.charAt(i) ^ b.charAt(i);
        return n == 0;
    }
}