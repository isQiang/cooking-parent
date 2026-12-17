package com.cooking.dao.manager;

import com.cooking.dao.entity.UserEntity;
import com.cooking.dao.mapper.UserMapper;
import org.springframework.stereotype.Component;

@Component
public class UserManager {
    private final UserMapper mapper;

    public UserManager(UserMapper mapper) {
        this.mapper = mapper;
    }

    public UserEntity findByUsername(String username) {
        return mapper.findByUsername(username);
    }

    public UserEntity findByPhone(String phone) {
        return mapper.findByPhone(phone);
    }

    public int insert(UserEntity user) {
        return mapper.insert(user);
    }

    public void updatePassword(Long userId, String passwordHash) {
        mapper.updatePassword(userId, passwordHash);
    }
}
