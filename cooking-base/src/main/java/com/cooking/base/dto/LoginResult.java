package com.cooking.base.dto;

/**
 * 登录成功返回结果，与小程序登录接入约定一致。
 *
 * @param token     JWT 令牌，业务接口通过 Authorization: Bearer {token} 携带
 * @param expiresIn 令牌有效期（秒），当前固定 12 小时
 * @param userId    用户 id
 * @param username  用户名（微信登录用户可能为 null）
 */
public record LoginResult(String token, long expiresIn, Long userId, String username) {
}