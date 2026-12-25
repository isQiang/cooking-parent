package com.cooking.dao.mapper;

import com.cooking.dao.entity.SysRoleMenuEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色-菜单关联 Mapper，SQL 见 resources/mapper/SysRoleMenuMapper.xml。
 */
@Mapper
public interface SysRoleMenuMapper {
    /**
     * 查询角色已授权的菜单 id 列表。
     *
     * @param roleId 角色 id
     * @return 菜单 id 列表
     */
    List<Long> listMenuIdsByRoleId(@Param("roleId") Long roleId);

    /**
     * 新增角色-菜单授权。
     *
     * @param entity 关联实体（roleId、menuId）
     * @return 影响行数
     */
    int insert(SysRoleMenuEntity entity);

    /**
     * 清空角色的全部菜单授权（重新授权时使用）。
     *
     * @param roleId 角色 id
     * @return 影响行数
     */
    int deleteByRoleId(@Param("roleId") Long roleId);

    /**
     * 删除某菜单的全部角色授权（删除菜单时使用）。
     *
     * @param menuId 菜单 id
     * @return 影响行数
     */
    int deleteByMenuId(@Param("menuId") Long menuId);
}
