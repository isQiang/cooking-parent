package com.cooking.base.session;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口角色校验注解：标记在 Controller 类或方法上，要求当前登录用户拥有指定角色编码之一。
 * <p>
 * 语义：{@code value} 中的角色编码为「或」关系，满足任意一个即可放行；
 * 标注该注解隐含要求登录（未登录返回 401），已登录但无匹配角色返回 403。
 * 方法上的注解优先于类上的注解；若同时标注 {@link RequirePermission}，两者都需满足。
 * 超级管理员角色 ROLE_SUPER_ADMIN 直接放行本校验。
 *
 * @see RequirePermission
 * @see RequireLogin
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {
    /**
     * 需要的角色编码（任一满足即可），如 {"ROLE_SUPER_ADMIN", "ROLE_OPERATOR"}。
     *
     * @return 角色编码数组
     */
    String[] value();
}
