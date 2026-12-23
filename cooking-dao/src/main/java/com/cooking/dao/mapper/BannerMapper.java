package com.cooking.dao.mapper;

import com.cooking.dao.entity.BannerEntity;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 首页轮播图表 Mapper，SQL 见 resources/mapper/BannerMapper.xml。
 */
@Mapper
public interface BannerMapper {
    /**
     * 启用中的轮播图，排序值升序。
     *
     * @return 轮播图列表
     */
    List<BannerEntity> listEnabled();
}