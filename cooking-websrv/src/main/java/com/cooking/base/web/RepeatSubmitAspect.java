package com.cooking.base.web;

import com.cooking.base.session.LoginSession;
import com.cooking.base.session.SessionAttributes;
import com.cooking.common.constant.RedisKey;
import com.cooking.common.constant.ResultCode;
import com.cooking.common.exception.BusinessException;
import com.cooking.common.util.HashUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

/**
 * 防重复提交切面：拦截标注 {@link RepeatSubmit} 的 Controller 方法，
 * 以「请求主体（登录用户 id / 令牌哈希 / 客户端 IP）+ 请求方法 + 请求路径 + 参数摘要」为 key，
 * 通过 Redis SET NX EX 在时间窗口内只放行第一次请求，重复提交返回 429；
 * 业务执行抛出异常时释放锁，允许用户修正后立即重试。
 */
@Aspect
@Component
public class RepeatSubmitAspect {
    private static final Logger log = LoggerFactory.getLogger(RepeatSubmitAspect.class);
    /** 默认防重时间窗口：3 秒 */
    private static final long DEFAULT_INTERVAL_MS = 3000L;

    @Autowired
    private StringRedisTemplate redis;
    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 环绕拦截 Controller 方法：首次请求加锁放行，窗口内重复请求拒绝。
     *
     * @param pjp 连接点
     * @return 目标方法返回值
     * @throws Throwable 目标方法抛出的异常（同时释放防重锁）
     */
    @Around("@annotation(com.cooking.base.web.RepeatSubmit)")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) return pjp.proceed();

        HttpServletRequest request = attributes.getRequest();
        RepeatSubmit annotation = ((MethodSignature) pjp.getSignature()).getMethod().getAnnotation(RepeatSubmit.class);
        long interval = annotation != null && annotation.interval() > 0 ? annotation.interval() : DEFAULT_INTERVAL_MS;

        String key = RedisKey.repeatSubmit(resolveIdentity(request), digest(request, pjp.getArgs()));
        Boolean acquired = redis.opsForValue().setIfAbsent(key, "1", interval, TimeUnit.MILLISECONDS);
        if (Boolean.FALSE.equals(acquired)) {
            log.warn("[REPEAT-SUBMIT] 拦截重复提交: {} {}", request.getMethod(), request.getRequestURI());
            throw new BusinessException(ResultCode.TOO_MANY_REQUESTS.code(), "请勿重复提交，请稍后再试");
        }
        try {
            return pjp.proceed();
        } catch (Throwable e) {
            // 业务执行失败时删除锁，允许用户修正后立即重试
            redis.delete(key);
            throw e;
        }
    }

    /**
     * 解析请求主体：优先登录用户 id，其次令牌哈希，最后退回客户端 IP。
     *
     * @param request 当前请求
     * @return 请求主体标识
     */
    private String resolveIdentity(HttpServletRequest request) {
        Object sessionAttr = request.getAttribute(SessionAttributes.LOGIN_SESSION);
        if (sessionAttr instanceof LoginSession session) {
            return "user:" + session.userId();
        }
        String authorization = request.getHeader("Authorization");
        if (authorization != null && !authorization.isBlank()) {
            return "token:" + HashUtils.sha256(authorization);
        }
        return "ip:" + resolveIp(request);
    }

    /**
     * 解析客户端 IP：优先取 X-Forwarded-For 第一个地址，否则取 remoteAddr。
     *
     * @param request 当前请求
     * @return 客户端 IP
     */
    private String resolveIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            String ip = (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
            if (!ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) return ip;
        }
        return request.getRemoteAddr();
    }

    /**
     * 计算请求摘要：请求方法 + 路径 + 查询串 + 业务参数统一 JSON 序列化后取 SHA-256，
     * 跳过登录会话、Servlet 对象、上传文件与校验结果。
     *
     * @param request 当前请求
     * @param args    目标方法参数
     * @return 64 位小写十六进制摘要
     */
    private String digest(HttpServletRequest request, Object[] args) {
        StringBuilder raw = new StringBuilder();
        raw.append(request.getMethod()).append(' ').append(request.getRequestURI());
        if (request.getQueryString() != null) raw.append('?').append(request.getQueryString());
        for (Object arg : args) {
            if (arg == null || arg instanceof LoginSession || arg instanceof HttpServletRequest
                    || arg instanceof HttpServletResponse || arg instanceof MultipartFile
                    || arg instanceof BindingResult) {
                continue;
            }
            raw.append('|').append(toJson(arg));
        }
        return HashUtils.sha256(raw.toString());
    }

    /**
     * 参数转 JSON，序列化失败时退回 toString，保证摘要计算不抛异常。
     *
     * @param value 参数值
     * @return JSON 字符串
     */
    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return String.valueOf(value);
        }
    }
}
