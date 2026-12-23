package com.cooking.dao.mapper;

import com.cooking.dao.entity.AppConfigEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 应用配置表 Mapper，SQL 见 resources/mapper/AppConfigMapper.xml。
 */
@Mapper
public interface AppConfigMapper {
    /**
     * 按键查配置。
     *
     * @param configKey 配置键，如 specialty_limit
     * @return 配置实体，不存在返回 null
     */
    AppConfigEntity findByKey(@Param("configKey") String configKey);
}