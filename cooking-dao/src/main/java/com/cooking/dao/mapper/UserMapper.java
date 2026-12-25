package com.cooking.dao.mapper;

import com.cooking.dao.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户表 Mapper，SQL 见 resources/mapper/UserMapper.xml。
 */
@Mapper
public interface UserMapper {
    /**
     * 按用户名查用户（密码登录用）。
     *
     * @param username 用户名
     * @return 用户实体，不存在返回 null
     */
    UserEntity findByUsername(@Param("username") String username);

    /**
     * 按手机号查用户（短信登录 / 注册查重用）。
     *
     * @param phone 手机号
     * @return 用户实体，不存在返回 null
     */
    UserEntity findByPhone(@Param("phone") String phone);

    /**
     * 按微信 openid 查用户（微信登录用）。
     *
     * @param openid 微信 openid
     * @return 用户实体，不存在返回 null
     */
    UserEntity findByOpenid(@Param("openid") String openid);

    /**
     * 按主键查用户。
     *
     * @param id 用户 id
     * @return 用户实体，不存在返回 null
     */
    UserEntity findById(@Param("id") Long id);

    /**
     * 插入用户（选择性插入：null 字段走数据库默认值），回填自增 id。
     *
     * @param user 用户实体
     * @return 影响行数
     */
    int insert(UserEntity user);

    /**
     * 分页查询用户（管理端用户列表，按 id 倒序）。
     *
     * @param keyword 关键词（匹配用户名 / 昵称 / 手机号；为空表示不限）
     * @param offset  偏移量（从 0 开始）
     * @param limit   每页数量
     * @return 用户列表
     */
    List<UserEntity> page(@Param("keyword") String keyword, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计符合条件的用户数量（管理端分页总数）。
     *
     * @param keyword 关键词（匹配用户名 / 昵称 / 手机号；为空表示不限）
     * @return 用户总数
     */
    long count(@Param("keyword") String keyword);

    /**
     * 更新密码哈希。
     *
     * @param userId       用户 id
     * @param passwordHash BCrypt 哈希
     * @return 影响行数
     */
    int updatePassword(@Param("userId") Long userId, @Param("passwordHash") String passwordHash);

    /**
     * 更新个人资料（昵称 / 简介 / 头像 / 文字头像占位字）。
     *
     * @param userId     用户 id
     * @param nickname   昵称
     * @param bio        个性签名
     * @param avatarUrl  头像 URL（空串表示文字头像）
     * @param avatarText 文字头像占位字
     * @return 影响行数
     */
    int updateProfile(@Param("userId") Long userId,
                      @Param("nickname") String nickname,
                      @Param("bio") String bio,
                      @Param("avatarUrl") String avatarUrl,
                      @Param("avatarText") String avatarText);
}