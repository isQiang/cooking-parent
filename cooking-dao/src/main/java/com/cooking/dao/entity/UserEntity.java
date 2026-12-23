package com.cooking.dao.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户实体，对应表 users。
 * 支持手机号 / 用户名 / 微信 openid 三种登录身份（至少具备其一）。
 */
@Data
public class UserEntity {
	/** 用户 id（自增主键） */
	private Long id;
	/** 手机号（唯一，可为 null） */
	private String phone;
	/** 用户名（唯一，可为 null） */
	private String username;
	/** BCrypt 密码哈希（微信登录用户为 null） */
	private String passwordHash;
	/** 昵称（最长 12 字，空串时接口侧兜底默认昵称） */
	private String nickname;
	/** 头像图片 URL，空串表示使用文字头像 */
	private String avatarUrl;
	/** 文字头像占位字（取昵称首字） */
	private String avatarText;
	/** 文字头像渐变背景（CSS linear-gradient） */
	private String avatarGradient;
	/** 个性签名（最长 40 字） */
	private String bio;
	/** 微信小程序 openid（唯一，可为 null） */
	private String openid;
	/** 注册时间（前端「下厨第 N 天」的起点） */
	private LocalDateTime createdAt;
	/** 最近更新时间 */
	private LocalDateTime updatedAt;
}