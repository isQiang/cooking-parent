package com.cooking.common;

import com.cooking.common.api.ApiResponse;
import com.cooking.common.constant.RedisKey;
import com.cooking.common.exception.BusinessException;
import com.cooking.common.util.HashUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 纯单元测试，不依赖 Spring 上下文、MySQL、Redis，可直接执行：
 * mvn test -pl cooking-websrv -am
 */
class CommonUtilsTest {

    @Test
    void sha256ProducesKnownHash() {
        // "abc" 的 SHA-256 是公开的标准值
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                HashUtils.sha256("abc"));
    }

    @Test
    void sha256IsDeterministicAndDistinct() {
        assertEquals(HashUtils.sha256("123456"), HashUtils.sha256("123456"));
        assertNotEquals(HashUtils.sha256("123456"), HashUtils.sha256("654321"));
    }

    @Test
    void apiResponseOk() {
        ApiResponse<Void> ok = ApiResponse.ok();
        assertEquals(0, ok.code());
        assertEquals("success", ok.message());
        assertNull(ok.data());

        ApiResponse<String> withData = ApiResponse.ok("hello");
        assertEquals("hello", withData.data());
    }

    @Test
    void apiResponseError() {
        ApiResponse<Void> err = ApiResponse.error(401, "用户名或密码错误");
        assertEquals(401, err.code());
        assertEquals("用户名或密码错误", err.message());
        assertNull(err.data());
    }

    @Test
    void businessExceptionCarriesCode() {
        BusinessException e = assertThrows(BusinessException.class, () -> {
            throw new BusinessException(429, "验证码发送过于频繁");
        });
        assertEquals(429, e.code());
        assertEquals("验证码发送过于频繁", e.getMessage());
    }

    @Test
    void redisKeyFormats() {
        assertEquals("cooking:auth:sms:13800138000", RedisKey.sms("13800138000"));
        assertEquals("cooking:auth:sms:send:13800138000", RedisKey.smsSend("13800138000"));
        assertEquals("cooking:auth:nonce:abc123", RedisKey.nonce("abc123"));
        assertEquals("cooking:auth:login:limit:127.0.0.1", RedisKey.loginLimit("127.0.0.1"));
        assertEquals("cooking:session:s1", RedisKey.session("s1"));
    }
}
