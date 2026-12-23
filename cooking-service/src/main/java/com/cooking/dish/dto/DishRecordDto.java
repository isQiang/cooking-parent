package com.cooking.dish.dto;

import com.cooking.common.util.TimeUtils;
import com.cooking.dao.entity.DishRecordEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * 做菜记录 DTO，字段与小程序 models/dish.ts 的 DishRecord 完全对齐。
 * id 用字符串（前端 wx:key / 路由参数均为字符串），createdAt 为毫秒时间戳。
 *
 * @param id          记录 id（字符串形式）
 * @param name        菜名
 * @param category    荤素分类：meat / veg / egg / other
 * @param spicy       辣度 0~3
 * @param rating      评分 1~5 星
 * @param note        下厨心得
 * @param images      配菜图 URL 列表（最多 6 张）
 * @param steps       流程图 URL 列表（最多 10 张）
 * @param video       流程视频 URL，空串表示没有
 * @param isPublic    是否展示到首页
 * @param isSpecialty 是否拿手好菜
 * @param createdAt   创建时间（毫秒时间戳）
 */
public record DishRecordDto(String id, String name, String category, int spicy, int rating, String note,
                            List<String> images, List<String> steps, String video,
                            boolean isPublic, boolean isSpecialty, long createdAt) {

    /**
     * 实体 → DTO（null 字段兜底成合法默认值，保证前端拿到的数据一定可渲染）。
     *
     * @param entity 做菜记录实体
     * @return 记录 DTO
     */
    public static DishRecordDto from(DishRecordEntity entity) {
        return new DishRecordDto(
                String.valueOf(entity.getId()),
                entity.getName(),
                entity.getCategory(),
                entity.getSpicy() == null ? 0 : entity.getSpicy(),
                entity.getRating() == null ? 3 : entity.getRating(),
                entity.getNote() == null ? "" : entity.getNote(),
                entity.getImages() == null ? new ArrayList<>() : entity.getImages(),
                entity.getSteps() == null ? new ArrayList<>() : entity.getSteps(),
                entity.getVideo() == null ? "" : entity.getVideo(),
                Boolean.TRUE.equals(entity.getIsPublic()),
                Boolean.TRUE.equals(entity.getIsSpecialty()),
                TimeUtils.toMillis(entity.getCreatedAt()));
    }
}