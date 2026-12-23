package com.cooking.favorite.dto;

/**
 * 收藏切换结果。
 *
 * @param favorited 切换后的收藏状态：true 已收藏 / false 已取消
 */
public record FavoriteToggleDto(boolean favorited) {
}