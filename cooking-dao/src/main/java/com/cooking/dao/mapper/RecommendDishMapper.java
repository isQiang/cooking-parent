package com.cooking.dao.mapper;

import com.cooking.dao.entity.RecommendDishEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 平台推荐菜谱表 Mapper，SQL 见 resources/mapper/RecommendDishMapper.xml。
 */
@Mapper
public interface RecommendDishMapper {
    /**
     * 全部上架菜谱，评分降序 → 人数降序 → 运营排序。
     *
     * @return 上架菜谱列表
     */
    List<RecommendDishEntity> listEnabled();

    /**
     * 条件筛选上架菜谱：菜名模糊 / 荤素 / 辣度 / 口味，空值或 all 表示不限。
     *
     * @param keyword  菜名关键词（可空）
     * @param category 荤素分类（可空 / all）
     * @param spicy    辣度 0~3（null 表示不限）
     * @param flavor   口味（可空 / all）
     * @return 筛选后的菜谱列表（评分降序）
     */
    List<RecommendDishEntity> query(@Param("keyword") String keyword,
                                    @Param("category") String category,
                                    @Param("spicy") Integer spicy,
                                    @Param("flavor") String flavor);

    /**
     * 按 id 查菜谱（含下架状态，由调用方判断 status）。
     *
     * @param id 菜谱 id，如 rec-cola-wings
     * @return 菜谱实体，不存在返回 null
     */
    RecommendDishEntity findById(@Param("id") String id);

    /**
     * 按 id 集合批量查菜谱。
     *
     * @param ids 菜谱 id 列表（调用方保证非空）
     * @return 菜谱列表
     */
    List<RecommendDishEntity> listByIds(@Param("ids") List<String> ids);
}