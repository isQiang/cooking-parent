package com.cooking.dao.manager;

import com.cooking.dao.entity.AppConfigEntity;
import com.cooking.dao.mapper.AppConfigMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 应用配置数据访问管理器。
 */
@Component
public class AppConfigManager {
    @Autowired
    private AppConfigMapper mapper;

    /** 按键查配置，不存在返回 null */
    public AppConfigEntity findByKey(String configKey) {
        return mapper.findByKey(configKey);
    }
}