package com.cooking.dao.manager;

import com.cooking.dao.entity.LevelRuleEntity;
import com.cooking.dao.mapper.LevelRuleMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 小炒等级规则数据访问管理器。
 */
@Component
public class LevelRuleManager {
    private final LevelRuleMapper mapper;

    public LevelRuleManager(LevelRuleMapper mapper) {
        this.mapper = mapper;
    }

    /** 全部等级规则，等级升序 */
    public List<LevelRuleEntity> listAll() {
        return mapper.listAll();
    }
}