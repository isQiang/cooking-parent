package com.cooking.dao.manager;

import com.cooking.dao.entity.ChangelogEntity;
import com.cooking.dao.mapper.ChangelogMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 版本更新内容数据访问管理器。
 */
@Component
public class ChangelogManager {
    private final ChangelogMapper mapper;

    public ChangelogManager(ChangelogMapper mapper) {
        this.mapper = mapper;
    }

    /** 启用中的版本更新，新版本在前 */
    public List<ChangelogEntity> listEnabled() {
        return mapper.listEnabled();
    }
}