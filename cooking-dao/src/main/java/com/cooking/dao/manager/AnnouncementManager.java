package com.cooking.dao.manager;

import com.cooking.dao.entity.AnnouncementEntity;
import com.cooking.dao.mapper.AnnouncementMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 首页公告数据访问管理器。
 */
@Component
public class AnnouncementManager {
    private final AnnouncementMapper mapper;

    public AnnouncementManager(AnnouncementMapper mapper) {
        this.mapper = mapper;
    }

    /** 启用中的公告，排序值升序 */
    public List<AnnouncementEntity> listEnabled() {
        return mapper.listEnabled();
    }
}