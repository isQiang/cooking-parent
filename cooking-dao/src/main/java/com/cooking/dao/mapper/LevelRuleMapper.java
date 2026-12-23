package com.cooking.dao.mapper;

import com.cooking.dao.entity.LevelRuleEntity;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 小炒等级规则表 Mapper，SQL 见 resources/mapper/LevelRuleMapper.xml。
 */
@Mapper
public interface LevelRuleMapper {
    /**
     * 全部等级规则，等级升序（逐级达成判断用）。
     *
     * @return 等级规则列表
     */
    List<LevelRuleEntity> listAll();
}