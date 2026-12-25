package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统菜单 / 权限点实体，对应表 sys_menu。
 * 通过 parentId 组成「目录 dir → 菜单 menu → 按钮 button」树；
 * permission 为接口鉴权标识（如 dish:create），空串表示仅用于展示、不参与鉴权。
 */
@Data
public class SysMenuEntity {
    /** 菜单 id */
    private Long id;
    /** 父菜单 id，0 表示顶级 */
    private Long parentId;
    /** 菜单编码（唯一） */
    private String menuCode;
    /** 菜单名称 */
    private String menuName;
    /** 类型：dir 目录 / menu 菜单 / button 按钮 */
    private String menuType;
    /** 前端路由或页面路径（按钮可为空串） */
    private String path;
    /** 图标（emoji 或图标名） */
    private String icon;
    /** 权限标识，如 dish:create；空串表示不参与鉴权 */
    private String permission;
    /** 同级排序值，越小越靠前 */
    private Integer sort;
    /** 是否在菜单中显示：true 显示 / false 隐藏 */
    private Boolean visible;
    /** 是否启用：true 启用 / false 停用（停用后其权限失效） */
    private Boolean enabled;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 更新时间 */
    private LocalDateTime updatedAt;
}
