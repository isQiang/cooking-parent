package com.cooking.base.session;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记需要登录才能访问的 Controller 类或方法。
 * 由 AuthInterceptor 统一校验：未携带有效 Bearer token 时返回 401。
 * 未标记的接口为「可选登录」：带了合法 token 就注入 LoginSession，匿名也可访问。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireLogin {
}