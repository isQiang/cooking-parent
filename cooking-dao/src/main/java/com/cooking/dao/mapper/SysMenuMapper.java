package com.cooking.dao.mapper;

import com.cooking.dao.entity.SysMenuEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统菜单 / 权限点 Mapper，SQL 见 resources/mapper/SysMenuMapper.xml。
 */
@Mapper
public interface SysMenuMapper {
    /**
     * 查询全部菜单（按 sort、id 升序，包含隐藏 / 停用项，供管理端使用）。
     *
     * @return 菜单列表
     */
    List<SysMenuEntity> listAll();

    /**
     * 按主键查菜单。
     *
     * @param id 菜单 id
     * @return 菜单实体，不存在返回 null
     */
    SysMenuEntity findById(@Param("id") Long id);

    /**
     * 按菜单编码查菜单（创建 / 更新时查重）。
     *
     * @param menuCode 菜单编码
     * @return 菜单实体，不存在返回 null
     */
    SysMenuEntity findByCode(@Param("menuCode") String menuCode);

    /**
     * 查询用户通过启用角色获得的菜单 / 权限点（角色与菜单均需启用；按 sort、id 升序）。
     *
     * @param userId 用户 id
     * @return 去重后的菜单列表
     */
    List<SysMenuEntity> listByUserId(@Param("userId") Long userId);

    /**
     * 统计直接子菜单数量（删除前校验是否还有子节点）。
     *
     * @param parentId 父菜单 id
     * @return 子菜单数量
     */
    int countByParentId(@Param("parentId") Long parentId);

    /**
     * 新增菜单，回填自增 id。
     *
     * @param entity 菜单实体
     * @return 影响行数
     */
    int insert(SysMenuEntity entity);

    /**
     * 更新菜单全部可编辑字段。
     *
     * @param entity 菜单实体（需带 id）
     * @return 影响行数
     */
    int update(SysMenuEntity entity);

    /**
     * 删除菜单（调用方需先清理角色菜单关联）。
     *
     * @param id 菜单 id
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);
}
