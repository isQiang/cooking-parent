package com.cooking.dao.mapper;

import com.cooking.dao.entity.SysRoleEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统角色 Mapper，SQL 见 resources/mapper/SysRoleMapper.xml。
 */
@Mapper
public interface SysRoleMapper {
    /**
     * 查询全部角色（按 sort、id 升序，包含停用角色，供管理端使用）。
     *
     * @return 角色列表
     */
    List<SysRoleEntity> listAll();

    /**
     * 按主键查角色。
     *
     * @param id 角色 id
     * @return 角色实体，不存在返回 null
     */
    SysRoleEntity findById(@Param("id") Long id);

    /**
     * 按角色编码查角色。
     *
     * @param roleCode 角色编码，如 ROLE_USER
     * @return 角色实体，不存在返回 null
     */
    SysRoleEntity findByCode(@Param("roleCode") String roleCode);

    /**
     * 查询用户已授予且处于启用状态的角色（权限计算用）。
     *
     * @param userId 用户 id
     * @return 角色列表，无角色返回空集合
     */
    List<SysRoleEntity> listByUserId(@Param("userId") Long userId);

    /**
     * 新增角色，回填自增 id。
     *
     * @param entity 角色实体
     * @return 影响行数
     */
    int insert(SysRoleEntity entity);

    /**
     * 更新角色（名称 / 说明 / 排序 / 启停，角色编码不可改）。
     *
     * @param entity 角色实体（需带 id）
     * @return 影响行数
     */
    int update(SysRoleEntity entity);

    /**
     * 删除角色（调用方需先清理关联的用户角色 / 角色菜单）。
     *
     * @param id 角色 id
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);
}
