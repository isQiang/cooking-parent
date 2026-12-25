package com.cooking.dao.manager;

import com.cooking.dao.entity.ChangelogEntity;
import com.cooking.dao.mapper.ChangelogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 版本更新内容数据访问管理器。
 */
@Component
public class ChangelogManager {
    @Autowired
    private ChangelogMapper mapper;

    /** 启用中的版本更新，新版本在前 */
    public List<ChangelogEntity> listEnabled() {
        return mapper.listEnabled();
    }
}