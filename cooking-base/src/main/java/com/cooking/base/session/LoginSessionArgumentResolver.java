package com.cooking.base.session;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * 让 Controller 方法直接声明 LoginSession 参数：
 * 已登录时注入会话，匿名接口注入 null（需登录的接口由拦截器保证非空）。
 */
public class LoginSessionArgumentResolver implements HandlerMethodArgumentResolver {
    /**
     * 仅支持 LoginSession 类型的参数。
     *
     * @param parameter 方法参数
     * @return 是否支持
     */
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return LoginSession.class.equals(parameter.getParameterType());
    }

    /**
     * 从请求上下文取出拦截器放入的登录会话。
     *
     * @param parameter   方法参数
     * @param mavContainer 视图容器（未使用）
     * @param webRequest  当前请求
     * @param binderFactory 绑定工厂（未使用）
     * @return 登录会话；匿名时为 null
     */
    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        return webRequest.getAttribute(SessionAttributes.LOGIN_SESSION, RequestAttributes.SCOPE_REQUEST);
    }
}