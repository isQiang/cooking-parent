package com.cooking.base.session;

/** 登录态在请求上下文中的存放位置常量 */
public final class SessionAttributes {
    /** HttpServletRequest attribute key：当前请求的 LoginSession（匿名时为 null） */
    public static final String LOGIN_SESSION = "cooking.login.session";

    private SessionAttributes() {
    }
}