package com.cooking.dao.mapper;

import com.cooking.dao.entity.ChangelogEntity;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 版本更新内容表 Mapper，SQL 见 resources/mapper/ChangelogMapper.xml。
 */
@Mapper
public interface ChangelogMapper {
    /**
     * 启用中的版本更新，新版本在前（排序值升序 → 发布日期降序）。
     *
     * @return 版本更新列表
     */
    List<ChangelogEntity> listEnabled();
}