package com.cooking.common.constant;

public final class RedisKey {
    private RedisKey() {
    }

    public static String sms(String phone) {
        return "cooking:auth:sms:" + phone;
    }

    public static String smsSend(String phone) {
        return "cooking:auth:sms:send:" + phone;
    }

    public static String nonce(String value) {
        return "cooking:auth:nonce:" + value;
    }

    public static String loginLimit(String ip) {
        return "cooking:auth:login:limit:" + ip;
    }

    public static String session(String id) {
        return "cooking:session:" + id;
    }
}
