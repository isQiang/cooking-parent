package com.cooking.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * 哈希工具类。
 */
public final class HashUtils {
    private HashUtils() {
    }

    /**
     * 计算字符串的 SHA-256 摘要（小写十六进制）。
     * 用于短信验证码落 Redis 前的哈希存储，避免明文验证码泄露。
     *
     * @param value 原始字符串
     * @return 64 位小写十六进制摘要
     */
    public static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}