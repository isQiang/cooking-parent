package com.cooking.home.dto;

import java.util.List;

/**
 * 首页小炒列表分页结果，对齐小程序 services/feed.ts 的 HomeDishPage。
 *
 * @param list       当前页的菜品视图列表
 * @param total      筛选后的总条数
 * @param page       当前页码（越界时已收敛到合法范围，从 1 开始）
 * @param pageSize   每页数量
 * @param totalPages 总页数（至少为 1）
 */
public record HomeDishPageDto(List<DishViewDto> list, int total, int page, int pageSize, int totalPages) {
}