package com.cooking.dao.manager;

import com.cooking.dao.entity.SysRoleEntity;
import com.cooking.dao.mapper.SysRoleMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 系统角色数据访问管理器：Service 层统一通过 Manager 访问数据库。
 */
@Component
public class SysRoleManager {
    private final SysRoleMapper mapper;

    public SysRoleManager(SysRoleMapper mapper) {
        this.mapper = mapper;
    }

    /** 查询全部角色（含停用，按 sort、id 升序） */
    public List<SysRoleEntity> listAll() {
        return mapper.listAll();
    }

    /** 按主键查角色，不存在返回 null */
    public SysRoleEntity findById(Long id) {
        return mapper.findById(id);
    }

    /** 按角色编码查角色，不存在返回 null */
    public SysRoleEntity findByCode(String roleCode) {
        return mapper.findByCode(roleCode);
    }

    /** 查询用户已授予且启用中的角色（权限计算用） */
    public List<SysRoleEntity> listByUserId(Long userId) {
        return mapper.listByUserId(userId);
    }

    /** 新增角色并回填自增 id，返回影响行数 */
    public int insert(SysRoleEntity entity) {
        return mapper.insert(entity);
    }

    /** 更新角色（名称 / 说明 / 排序 / 启停），返回影响行数 */
    public int update(SysRoleEntity entity) {
        return mapper.update(entity);
    }

    /** 删除角色，返回影响行数（关联数据由 Service 先行清理） */
    public int deleteById(Long id) {
        return mapper.deleteById(id);
    }
}
