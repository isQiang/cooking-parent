package com.cooking.common.util;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 时间工具：LocalDateTime ↔ 毫秒时间戳。
 * 数据库统一存 TIMESTAMP / LocalDateTime，小程序侧统一使用毫秒时间戳，转换集中在这一处。
 */
public final class TimeUtils {
    private TimeUtils() {
    }

    /**
     * 把数据库时间转成毫秒时间戳（按服务器默认时区，部署环境为 Asia/Shanghai）。
     *
     * @param time 数据库时间，可为 null
     * @return 毫秒时间戳；入参为 null 时返回 0
     */
    public static long toMillis(LocalDateTime time) {
        if (time == null) return 0L;
        return time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}