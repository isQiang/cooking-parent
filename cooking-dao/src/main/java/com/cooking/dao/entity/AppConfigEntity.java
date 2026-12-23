package com.cooking.dao.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 应用配置实体，对应表 app_configs（key-value）。
 * 存放可运营调整的开关 / 上限，如拿手好菜数量上限。
 */
@Data
public class AppConfigEntity {
    /** 配置键（主键），如 specialty_limit / favorite_limit */
    private String configKey;
    /** 配置值（字符串存储，读取侧按需转型） */
    private String configValue;
    /** 配置说明 */
    private String remark;
    /** 最近更新时间 */
    private LocalDateTime updatedAt;
}