package com.cooking.config.service;

import com.cooking.dao.entity.AppConfigEntity;
import com.cooking.dao.manager.AppConfigManager;
import org.springframework.stereotype.Service;

/**
 * 应用配置读取服务（app_configs 表），带默认值兜底。
 * 用于可运营调整的上限 / 开关，如拿手好菜数量、收藏上限、首页分页大小。
 */
@Service
public class AppConfigService {
    private final AppConfigManager configs;

    public AppConfigService(AppConfigManager configs) {
        this.configs = configs;
    }

    /**
     * 读取字符串配置。
     *
     * @param key          配置键
     * @param defaultValue 缺省值（配置不存在 / 为空时返回）
     * @return 配置值
     */
    public String getString(String key, String defaultValue) {
        AppConfigEntity entity = configs.findByKey(key);
        if (entity == null || entity.getConfigValue() == null || entity.getConfigValue().isBlank()) {
            return defaultValue;
        }
        return entity.getConfigValue();
    }

    /**
     * 读取整数配置（解析失败时返回缺省值）。
     *
     * @param key          配置键
     * @param defaultValue 缺省值
     * @return 配置整数值
     */
    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(getString(key, String.valueOf(defaultValue)).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}