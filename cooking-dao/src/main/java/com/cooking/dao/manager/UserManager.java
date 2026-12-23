package com.cooking.dao.manager;

import com.cooking.dao.entity.UserEntity;
import com.cooking.dao.mapper.UserMapper;
import org.springframework.stereotype.Component;

/**
 * 用户数据访问管理器：Service 层统一通过 Manager 访问数据库（不直接注入 Mapper）。
 */
@Component
public class UserManager {
    private final UserMapper mapper;

    public UserManager(UserMapper mapper) {
        this.mapper = mapper;
    }

    /** 按用户名查用户，不存在返回 null */
    public UserEntity findByUsername(String username) {
        return mapper.findByUsername(username);
    }

    /** 按手机号查用户，不存在返回 null */
    public UserEntity findByPhone(String phone) {
        return mapper.findByPhone(phone);
    }

    /** 按微信 openid 查用户，不存在返回 null */
    public UserEntity findByOpenid(String openid) {
        return mapper.findByOpenid(openid);
    }

    /** 按主键查用户，不存在返回 null */
    public UserEntity findById(Long id) {
        return mapper.findById(id);
    }

    /** 插入用户并回填自增 id，返回影响行数 */
    public int insert(UserEntity user) {
        return mapper.insert(user);
    }

    /** 更新密码哈希 */
    public void updatePassword(Long userId, String passwordHash) {
        mapper.updatePassword(userId, passwordHash);
    }

    /** 更新个人资料（昵称 / 简介 / 头像 / 文字头像占位字） */
    public void updateProfile(Long userId, String nickname, String bio, String avatarUrl, String avatarText) {
        mapper.updateProfile(userId, nickname, bio, avatarUrl, avatarText);
    }
}