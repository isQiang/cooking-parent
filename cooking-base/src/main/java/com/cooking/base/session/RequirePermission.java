package com.cooking.base.session;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口权限校验注解：标记在 Controller 类或方法上，要求当前登录用户具备指定权限标识之一。
 * <p>
 * 语义：{@code value} 中的权限标识为「或」关系，满足任意一个即可放行；
 * 标注该注解隐含要求登录（未登录返回 401），已登录但权限不足返回 403。
 * 方法上的注解优先于类上的注解。
 * <p>
 * 权限标识来自 sys_menu.permission（如 dish:create、admin:role:list），
 * 用户权限 = 其启用角色在 sys_role_menu 中授权的启用菜单的 permission 集合；
 * 超级管理员角色 ROLE_SUPER_ADMIN 直接放行全部权限。
 *
 * @see RequireRole
 * @see RequireLogin
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {
    /**
     * 需要的权限标识（任一满足即可），如 {"dish:list"} 或 {"admin:role:list", "admin:role:update"}。
     *
     * @return 权限标识数组
     */
    String[] value();
}
