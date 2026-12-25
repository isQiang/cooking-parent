package com.cooking.dao.manager;

import com.cooking.dao.entity.SysUserRoleEntity;
import com.cooking.dao.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 用户-角色关联数据访问管理器：Service 层统一通过 Manager 访问数据库。
 */
@Component
public class SysUserRoleManager {
    private final SysUserRoleMapper mapper;

    public SysUserRoleManager(SysUserRoleMapper mapper) {
        this.mapper = mapper;
    }

    /** 查询用户直接绑定的角色 id 列表 */
    public List<Long> listRoleIdsByUserId(Long userId) {
        return mapper.listRoleIdsByUserId(userId);
    }

    /** 统计用户绑定了多少条角色记录 */
    public int countByUserId(Long userId) {
        return mapper.countByUserId(userId);
    }

    /** 统计某角色下绑定了多少用户 */
    public int countByRoleId(Long roleId) {
        return mapper.countByRoleId(roleId);
    }

    /** 给用户新增一个角色关联，返回影响行数 */
    public int insert(Long userId, Long roleId) {
        SysUserRoleEntity entity = new SysUserRoleEntity();
        entity.setUserId(userId);
        entity.setRoleId(roleId);
        return mapper.insert(entity);
    }

    /** 删除用户的全部角色关联，返回影响行数 */
    public int deleteByUserId(Long userId) {
        return mapper.deleteByUserId(userId);
    }

    /** 删除某角色下的全部用户关联，返回影响行数 */
    public int deleteByRoleId(Long roleId) {
        return mapper.deleteByRoleId(roleId);
    }
}
