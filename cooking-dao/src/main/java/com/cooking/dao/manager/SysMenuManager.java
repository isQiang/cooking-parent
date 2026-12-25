package com.cooking.dao.manager;

import com.cooking.dao.entity.SysMenuEntity;
import com.cooking.dao.mapper.SysMenuMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 系统菜单 / 权限点数据访问管理器：Service 层统一通过 Manager 访问数据库。
 */
@Component
public class SysMenuManager {
    private final SysMenuMapper mapper;

    public SysMenuManager(SysMenuMapper mapper) {
        this.mapper = mapper;
    }

    /** 查询全部菜单（含隐藏 / 停用，按 sort、id 升序） */
    public List<SysMenuEntity> listAll() {
        return mapper.listAll();
    }

    /** 按主键查菜单，不存在返回 null */
    public SysMenuEntity findById(Long id) {
        return mapper.findById(id);
    }

    /** 按菜单编码查菜单，不存在返回 null */
    public SysMenuEntity findByCode(String menuCode) {
        return mapper.findByCode(menuCode);
    }

    /** 查询用户通过启用角色获得的菜单 / 权限点（去重） */
    public List<SysMenuEntity> listByUserId(Long userId) {
        return mapper.listByUserId(userId);
    }

    /** 统计某父节点下的直接子菜单数量 */
    public int countByParentId(Long parentId) {
        return mapper.countByParentId(parentId);
    }

    /** 新增菜单并回填自增 id，返回影响行数 */
    public int insert(SysMenuEntity entity) {
        return mapper.insert(entity);
    }

    /** 更新菜单，返回影响行数 */
    public int update(SysMenuEntity entity) {
        return mapper.update(entity);
    }

    /** 删除菜单，返回影响行数（关联数据由 Service 先行清理） */
    public int deleteById(Long id) {
        return mapper.deleteById(id);
    }
}
