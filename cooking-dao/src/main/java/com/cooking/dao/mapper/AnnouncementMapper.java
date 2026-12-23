package com.cooking.dao.mapper;

import com.cooking.dao.entity.AnnouncementEntity;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 首页公告表 Mapper，SQL 见 resources/mapper/AnnouncementMapper.xml。
 */
@Mapper
public interface AnnouncementMapper {
    /**
     * 启用中的公告，排序值升序。
     *
     * @return 公告列表
     */
    List<AnnouncementEntity> listEnabled();
}