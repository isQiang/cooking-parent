package com.cooking.dao.manager;

import com.cooking.dao.entity.BannerEntity;
import com.cooking.dao.mapper.BannerMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 首页轮播图数据访问管理器。
 */
@Component
public class BannerManager {
    private final BannerMapper mapper;

    public BannerManager(BannerMapper mapper) {
        this.mapper = mapper;
    }

    /** 启用中的轮播图，排序值升序 */
    public List<BannerEntity> listEnabled() {
        return mapper.listEnabled();
    }
}