package com.cooking.user.dto;

/**
 * 个人资料 DTO，对齐小程序 models/user.ts 的 UserProfile。
 *
 * @param nickname       昵称
 * @param avatarUrl      头像图片 URL，空串表示使用文字头像
 * @param avatarText     文字头像占位字（昵称首字）
 * @param avatarGradient 文字头像渐变背景（CSS linear-gradient）
 * @param bio            个性签名
 * @param joinedAt       加入时间（毫秒时间戳），前端据此计算「下厨第 N 天」
 */
public record UserProfileDto(String nickname, String avatarUrl, String avatarText,
                             String avatarGradient, String bio, long joinedAt) {
}