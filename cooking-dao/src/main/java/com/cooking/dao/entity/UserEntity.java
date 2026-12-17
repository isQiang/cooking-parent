package com.cooking.dao.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserEntity {
	private Long id;
	private String phone;
	private String username;
	private String passwordHash;
	private String nickname;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
