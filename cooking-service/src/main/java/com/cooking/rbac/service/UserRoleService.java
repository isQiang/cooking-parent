package com.cooking.rbac.service;

import com.cooking.common.exception.BusinessException;
import com.cooking.common.util.TimeUtils;
import com.cooking.dao.entity.SysRoleEntity;
import com.cooking.dao.entity.UserEntity;
import com.cooking.dao.manager.SysRoleManager;
import com.cooking.dao.manager.SysUserRoleManager;
import com.cooking.dao.manager.UserManager;
import com.cooking.rbac.dto.AdminUserDto;
import com.cooking.rbac.dto.PageDto;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 管理端用户角色服务：分页查询用户及其角色、重新分配用户角色。
 * 安全约束：至少保留一个超级管理员；分配后至少保留一个角色。
 */
@Service
public class UserRoleService {
    /** 默认每页数量 */
    private static final int DEFAULT_PAGE_SIZE = 20;
    /** 每页数量上限 */
    private static final int MAX_PAGE_SIZE = 100;

    private final UserManager users;
    private final SysRoleManager roles;
    private final SysUserRoleManager userRoles;

    public UserRoleService(UserManager users, SysRoleManager roles, SysUserRoleManager userRoles) {
        this.users = users;
        this.roles = roles;
        this.userRoles = userRoles;
    }

    /**
     * 分页查询用户列表（附带每个用户已绑定的角色 id 与角色编码）。
     *
     * @param page     页码（从 1 开始，越界自动收敛到合法范围）
     * @param pageSize 每页数量（1~100，默认 20）
     * @param keyword  关键词（匹配用户名 / 昵称 / 手机号，可空）
     * @return 分页结果
     */
    public PageDto<AdminUserDto> page(int page, int pageSize, String keyword) {
        int size = pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(MAX_PAGE_SIZE, pageSize);
        int p = Math.max(1, page);
        String kw = keyword == null ? "" : keyword.trim();
        long total = users.count(kw);
        int totalPages = (int) Math.max(1, (total + size - 1) / size);
        if (p > totalPages) p = totalPages;
        List<UserEntity> rows = users.page(kw, (p - 1) * size, size);
        Map<Long, SysRoleEntity> roleMap = roleMap();
        List<AdminUserDto> list = new ArrayList<>(rows.size());
        for (UserEntity user : rows) list.add(toDto(user, roleMap));
        return PageDto.of(list, total, p, size);
    }

    /**
     * 查询某用户的角色 id 列表（用于管理端角色勾选回显）。
     *
     * @param userId 用户 id
     * @return 角色 id 列表
     * @throws BusinessException 404 用户不存在
     */
    public List<Long> roleIdsOfUser(Long userId) {
        requireUser(userId);
        return userRoles.listRoleIdsByUserId(userId);
    }

    /**
     * 重新分配用户角色（整体覆盖）：至少一个角色、角色必须存在；
     * 若移除的是系统最后一个超级管理员则拒绝。
     *
     * @param userId  用户 id
     * @param roleIds 角色 id 列表（不能为空）
     * @return 更新后的用户信息（含最新角色）
     * @throws BusinessException 404 用户不存在；400 参数不合法 / 最后一个超级管理员
     */
    public AdminUserDto assignRoles(Long userId, List<Long> roleIds) {
        requireUser(userId);
        List<Long> wanted = roleIds == null ? List.of()
                : roleIds.stream().filter(Objects::nonNull).distinct().toList();
        if (wanted.isEmpty()) throw new BusinessException(400, "至少保留一个角色");
        Map<Long, SysRoleEntity> roleMap = roleMap();
        for (Long roleId : wanted) {
            if (!roleMap.containsKey(roleId)) throw new BusinessException(400, "角色不存在：" + roleId);
        }
        SysRoleEntity superRole = roles.findByCode(PermissionService.ROLE_SUPER_ADMIN);
        if (superRole != null) {
            List<Long> current = userRoles.listRoleIdsByUserId(userId);
            boolean wasSuper = current.contains(superRole.getId());
            boolean keepSuper = wanted.contains(superRole.getId());
            if (wasSuper && !keepSuper && userRoles.countByRoleId(superRole.getId()) <= 1) {
                throw new BusinessException(400, "系统至少保留一个超级管理员，不能移除该账号的超级管理员角色");
            }
        }
        userRoles.deleteByUserId(userId);
        for (Long roleId : wanted) userRoles.insert(userId, roleId);
        return toDto(requireUser(userId), roleMap);
    }

    /**
     * 校验用户存在，不存在抛 404。
     *
     * @param userId 用户 id
     * @return 用户实体
     */
    private UserEntity requireUser(Long userId) {
        if (userId == null) throw new BusinessException(400, "用户 id 不能为空");
        UserEntity user = users.findById(userId);
        if (user == null) throw new BusinessException(404, "用户不存在");
        return user;
    }

    /**
     * 全部角色按 id 建索引（删除角色时关联已清理，此处以现存角色为准）。
     *
     * @return 角色 id → 角色实体
     */
    private Map<Long, SysRoleEntity> roleMap() {
        Map<Long, SysRoleEntity> map = new LinkedHashMap<>();
        for (SysRoleEntity role : roles.listAll()) map.put(role.getId(), role);
        return map;
    }

    /**
     * 组装管理端用户 DTO。
     *
     * @param user    用户实体
     * @param roleMap 角色索引
     * @return 用户 DTO
     */
    private AdminUserDto toDto(UserEntity user, Map<Long, SysRoleEntity> roleMap) {
        List<Long> roleIds = userRoles.listRoleIdsByUserId(user.getId());
        List<String> roleCodes = new ArrayList<>();
        for (Long roleId : roleIds) {
            SysRoleEntity role = roleMap.get(roleId);
            if (role != null) roleCodes.add(role.getRoleCode());
        }
        return new AdminUserDto(user.getId(), user.getPhone(), user.getUsername(), user.getNickname(),
                user.getAvatarUrl() == null ? "" : user.getAvatarUrl(), user.getBio() == null ? "" : user.getBio(),
                roleIds, roleCodes, TimeUtils.toMillis(user.getCreatedAt()));
    }
}
