package com.cooking.dao.mapper;

import com.cooking.dao.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {
    UserEntity findByUsername(@Param("username") String username);

    UserEntity findByPhone(@Param("phone") String phone);

    int insert(UserEntity user);

    void updatePassword(Long userId, String passwordHash);
}
