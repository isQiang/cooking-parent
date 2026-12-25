package com.cooking.base.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 防重复提交注解：标记在 Controller 的新增 / 编辑接口方法上。
 * 同一请求主体在指定时间窗口内重复提交相同请求时，仅第一次放行，后续请求返回 429 提示。
 * 实现见 {@link RepeatSubmitAspect}（基于 Redis 的 SET NX EX 分布式锁）。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RepeatSubmit {
    /**
     * 防重时间窗口（毫秒），默认 3000 毫秒（3 秒）。
     *
     * @return 时间窗口（毫秒）
     */
    long interval() default 3000L;
}
