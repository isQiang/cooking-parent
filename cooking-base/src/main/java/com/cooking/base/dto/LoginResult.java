package com.cooking.base.dto;

public record LoginResult(String token, long expiresIn, Long userId, String username) {
}
