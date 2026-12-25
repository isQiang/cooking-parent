package com.cooking.common.constant;

/**
 * Redis Key 统一生成器：所有 key 以 cooking: 前缀分域，避免多业务共用 Redis 时冲突。
 */
public final class RedisKey {
    private RedisKey() {
    }

    /**
     * 短信验证码（存验证码的 SHA-256 哈希，5 分钟有效）。
     *
     * @param phone 手机号
     * @return cooking:auth:sms:{phone}
     */
    public static String sms(String phone) {
        return "cooking:auth:sms:" + phone;
    }

    /**
     * 短信发送频率锁（同一手机号 60 秒内只能发一次）。
     *
     * @param phone 手机号
     * @return cooking:auth:sms:send:{phone}
     */
    public static String smsSend(String phone) {
        return "cooking:auth:sms:send:" + phone;
    }

    /**
     * 认证请求 nonce 防重放标记（5 分钟内同一 nonce 只能用一次）。
     *
     * @param value 请求携带的随机 nonce
     * @return cooking:auth:nonce:{value}
     */
    public static String nonce(String value) {
        return "cooking:auth:nonce:" + value;
    }

    /**
     * 认证接口 IP 限流计数（同 IP 每分钟最多 10 次）。
     *
     * @param ip 客户端 IP
     * @return cooking:auth:login:limit:{ip}
     */
    public static String loginLimit(String ip) {
        return "cooking:auth:login:limit:" + ip;
    }

    /**
     * 已注销令牌黑名单（value 为 1，过期时间与令牌剩余有效期一致）。
     * 对应 JWT 的 jti，拦截器解析令牌时命中黑名单即视为无效。
     *
     * @param jti 令牌唯一标识（JWT ID）
     * @return cooking:auth:token:blacklist:{jti}
     */
    public static String tokenBlacklist(String jti) {
        return "cooking:auth:token:blacklist:" + jti;
    }

    /**
     * 登录会话（预留：当前 JWT 无状态校验，未使用 Redis 会话）。
     *
     * @param id 会话标识
     * @return cooking:session:{id}
     */
    public static String session(String id) {
        return "cooking:session:" + id;
    }

    /**
     * 防重复提交锁（值固定为 1，过期时间为防重时间窗口）。
     *
     * @param identity 请求主体标识（登录用户 id / 令牌哈希 / 客户端 IP）
     * @param digest   请求摘要（请求方法 + 路径 + 参数 SHA-256）
     * @return cooking:repeat-submit:{identity}:{digest}
     */
    public static String repeatSubmit(String identity, String digest) {
        return "cooking:repeat-submit:" + identity + ":" + digest;
    }
}