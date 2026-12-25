package com.cooking.dao.mapper;

import com.cooking.dao.entity.SysUserRoleEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户-角色关联 Mapper，SQL 见 resources/mapper/SysUserRoleMapper.xml。
 */
@Mapper
public interface SysUserRoleMapper {
    /**
     * 查询用户直接绑定的角色 id 列表（不区分角色是否启用）。
     *
     * @param userId 用户 id
     * @return 角色 id 列表
     */
    List<Long> listRoleIdsByUserId(@Param("userId") Long userId);

    /**
     * 统计用户绑定了几条角色记录（判断是否需要补默认角色）。
     *
     * @param userId 用户 id
     * @return 关联数量
     */
    int countByUserId(@Param("userId") Long userId);

    /**
     * 统计某角色下绑定了多少个用户（删除角色 / 摘除超级管理员前校验）。
     *
     * @param roleId 角色 id
     * @return 用户数量
     */
    int countByRoleId(@Param("roleId") Long roleId);

    /**
     * 新增用户-角色关联。
     *
     * @param entity 关联实体（userId、roleId）
     * @return 影响行数
     */
    int insert(SysUserRoleEntity entity);

    /**
     * 删除用户的全部角色关联（重新分配角色时使用）。
     *
     * @param userId 用户 id
     * @return 影响行数
     */
    int deleteByUserId(@Param("userId") Long userId);

    /**
     * 删除某角色下的全部用户关联（删除角色时使用）。
     *
     * @param roleId 角色 id
     * @return 影响行数
     */
    int deleteByRoleId(@Param("roleId") Long roleId);
}
