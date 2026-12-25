package com.cooking.dao.interceptor;

import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.cursor.Cursor;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.apache.ibatis.type.TypeHandlerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * MyBatis SQL 日志拦截器：拦截 Executor 的更新 / 查询 / 游标查询调用，
 * 在控制台输出 Mapper 方法、完整 SQL、绑定参数、执行耗时与结果行数。
 * 注册为 Spring Bean 后由 mybatis-spring-boot-starter 自动加入 MyBatis 插件链，覆盖所有 Mapper SQL。
 */
@Component
@Intercepts({
        @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}),
        @Signature(type = Executor.class, method = "query", args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
        @Signature(type = Executor.class, method = "query", args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class, CacheKey.class, BoundSql.class}),
        @Signature(type = Executor.class, method = "queryCursor", args = {MappedStatement.class, Object.class, RowBounds.class})
})
public class SqlLogInterceptor implements Interceptor {
    private static final Logger log = LoggerFactory.getLogger(SqlLogInterceptor.class);

    /**
     * 执行 SQL 并在控制台输出 SQL、参数与结果。
     *
     * @param invocation MyBatis 调用信息
     * @return 原方法返回值
     * @throws Throwable 原方法抛出的异常
     */
    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        Object[] args = invocation.getArgs();
        MappedStatement ms = (MappedStatement) args[0];
        // 6 参 query 直接携带 BoundSql，其余签名按入参重新生成
        BoundSql boundSql = (args.length == 6 && args[5] instanceof BoundSql bs) ? bs : ms.getBoundSql(args[1]);
        boolean logEnabled = log.isInfoEnabled();
        String sql = logEnabled ? formatSql(boundSql.getSql()) : null;
        String params = logEnabled ? formatParameters(ms.getConfiguration(), boundSql) : null;
        long start = System.nanoTime();
        try {
            Object result = invocation.proceed();
            long costMs = (System.nanoTime() - start) / 1_000_000;
            if (logEnabled) {
                log.info("[SQL] {} | 耗时 {}ms | 结果 {} | 参数 {} | 执行 SQL: {}",
                        ms.getId(), costMs, describeResult(result), params, sql);
            }
            return result;
        } catch (Throwable e) {
            if (logEnabled) {
                log.error("[SQL-ERROR] {} | 参数 {} | 执行 SQL: {} | 异常: {}", ms.getId(), params, sql, e.getMessage(), e);
            }
            throw e;
        }
    }

    /**
     * 把 SQL 中的换行 / 多余空白压缩为单个空格，便于控制台单行查看。
     *
     * @param sql 原始 SQL
     * @return 压缩后的 SQL
     */
    private static String formatSql(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }

    /**
     * 按 BoundSql 的参数映射解析出实际参数值并格式化（支持 @Param、实体属性、foreach 附加参数等）。
     *
     * @param configuration MyBatis 配置
     * @param boundSql      已生成的 BoundSql
     * @return 参数值列表文本
     */
    private static String formatParameters(Configuration configuration, BoundSql boundSql) {
        List<ParameterMapping> mappings = boundSql.getParameterMappings();
        if (mappings == null || mappings.isEmpty()) {
            return "[]";
        }
        Object parameterObject = boundSql.getParameterObject();
        TypeHandlerRegistry typeHandlerRegistry = configuration.getTypeHandlerRegistry();
        MetaObject metaObject = null;
        if (parameterObject != null && !typeHandlerRegistry.hasTypeHandler(parameterObject.getClass())) {
            metaObject = configuration.newMetaObject(parameterObject);
        }
        List<String> values = new ArrayList<>(mappings.size());
        for (ParameterMapping mapping : mappings) {
            String property = mapping.getProperty();
            Object value;
            if (boundSql.hasAdditionalParameter(property)) {
                value = boundSql.getAdditionalParameter(property);
            } else if (parameterObject == null) {
                value = null;
            } else if (typeHandlerRegistry.hasTypeHandler(parameterObject.getClass())) {
                value = parameterObject;
            } else if (metaObject != null && metaObject.hasGetter(property)) {
                value = metaObject.getValue(property);
            } else {
                value = null;
            }
            values.add(formatValue(value));
        }
        return values.toString();
    }

    /**
     * 格式化单个参数值：字符串 / 时间加单引号，字节数组只显示长度。
     *
     * @param value 参数值
     * @return 日志展示文本
     */
    private static String formatValue(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof CharSequence || value instanceof Character
                || value instanceof Date || value instanceof TemporalAccessor) {
            return "'" + value.toString().replace("'", "''") + "'";
        }
        if (value instanceof byte[] bytes) {
            return "<byte[" + bytes.length + "]>";
        }
        return String.valueOf(value);
    }

    /**
     * 描述执行结果：查询为结果行数，更新为影响行数。
     *
     * @param result 原方法返回值
     * @return 结果描述文本
     */
    private static String describeResult(Object result) {
        if (result instanceof List<?> list) {
            return list.size() + " 行";
        }
        if (result instanceof Integer rows) {
            return rows + " 行受影响";
        }
        if (result instanceof Cursor<?>) {
            return "游标";
        }
        return String.valueOf(result);
    }
}
