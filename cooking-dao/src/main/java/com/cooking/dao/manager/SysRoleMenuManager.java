package com.cooking.dao.manager;

import com.cooking.dao.entity.SysRoleMenuEntity;
import com.cooking.dao.mapper.SysRoleMenuMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 角色-菜单关联数据访问管理器：Service 层统一通过 Manager 访问数据库。
 */
@Component
public class SysRoleMenuManager {
    private final SysRoleMenuMapper mapper;

    public SysRoleMenuManager(SysRoleMenuMapper mapper) {
        this.mapper = mapper;
    }

    /** 查询角色已授权的菜单 id 列表 */
    public List<Long> listMenuIdsByRoleId(Long roleId) {
        return mapper.listMenuIdsByRoleId(roleId);
    }

    /** 给角色新增一个菜单授权，返回影响行数 */
    public int insert(Long roleId, Long menuId) {
        SysRoleMenuEntity entity = new SysRoleMenuEntity();
        entity.setRoleId(roleId);
        entity.setMenuId(menuId);
        return mapper.insert(entity);
    }

    /** 清空角色的全部菜单授权，返回影响行数 */
    public int deleteByRoleId(Long roleId) {
        return mapper.deleteByRoleId(roleId);
    }

    /** 删除某菜单的全部角色授权，返回影响行数 */
    public int deleteByMenuId(Long menuId) {
        return mapper.deleteByMenuId(menuId);
    }
}
