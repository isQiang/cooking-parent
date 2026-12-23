package com.cooking.dish.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 新增 / 编辑做菜记录的请求体，对齐小程序 services/dish.ts 的 NewDishInput。
 * 服务端仍会做范围收敛（与前端 normalize 行为一致），这里的校验用于挡住明显非法的请求。
 *
 * @param name     菜名（必填，最长 20 字）
 * @param category 荤素分类（必填）：meat / veg / egg / other，非法值兜底 other
 * @param spicy    辣度 0~3，缺省按 0
 * @param rating   评分 1~5 星，缺省按 3
 * @param note     下厨心得（最长 120 字）
 * @param images   配菜图 URL 列表（最多 6 张）
 * @param steps    流程图 URL 列表（最多 10 张）
 * @param video    流程视频 URL（最多 1 个，空串表示没有）
 * @param isPublic 是否展示到首页，缺省 false（仅自己可见）
 */
public record DishSaveRequest(
        @NotBlank(message = "菜名不能为空") @Size(max = 20, message = "菜名最长 20 字") String name,
        @NotBlank(message = "请选择分类") String category,
        @Min(value = 0, message = "辣度不合法") @Max(value = 3, message = "辣度不合法") Integer spicy,
        @Min(value = 1, message = "评分为 1~5 星") @Max(value = 5, message = "评分为 1~5 星") Integer rating,
        @Size(max = 120, message = "心得最长 120 字") String note,
        @Size(max = 6, message = "配菜图最多 6 张") List<String> images,
        @Size(max = 10, message = "流程图最多 10 张") List<String> steps,
        @Size(max = 512, message = "视频地址不合法") String video,
        Boolean isPublic) {
}