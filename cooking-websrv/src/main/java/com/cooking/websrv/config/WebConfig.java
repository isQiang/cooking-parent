package com.cooking.websrv.config;

import com.cooking.base.session.LoginSessionArgumentResolver;
import com.cooking.base.web.AuthInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * Web 配置：登录 / 权限拦截器（仅健康检查除外；认证接口的签名校验由 Controller 内完成）、
 * LoginSession 参数解析器、上传文件的静态资源映射（/uploads/** → cooking.upload.dir）。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AuthInterceptor authInterceptor;
    /** 上传文件目录（绝对路径） */
    private final Path uploadDir;

    public WebConfig(AuthInterceptor authInterceptor,
                     @Value("${cooking.upload.dir:./uploads}") String uploadDir) {
        this.authInterceptor = authInterceptor;
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /**
     * 注册登录与权限拦截器：覆盖 /api/v1/**，仅健康检查不拦截。
     * 认证接口（/api/v1/auth/login/**、sms/**、register）本身不做登录校验，
     * 而 /api/v1/auth/me、/api/v1/auth/logout 通过 @RequireLogin 校验 Bearer 令牌。
     *
     * @param registry 拦截器注册表
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/v1/**")
                .excludePathPatterns("/api/v1/health");
    }

    /**
     * 注册 LoginSession 参数解析器：Controller 方法可直接声明 LoginSession 参数。
     *
     * @param resolvers 解析器列表
     */
    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new LoginSessionArgumentResolver());
    }

    /**
     * 上传文件静态资源映射：/uploads/** 直接读磁盘目录。
     *
     * @param registry 资源处理器注册表
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadDir.toUri().toString());
    }
}