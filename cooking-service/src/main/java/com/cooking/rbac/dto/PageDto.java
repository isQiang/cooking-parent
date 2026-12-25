package com.cooking.rbac.dto;

import java.util.List;

/**
 * 通用分页返回对象。
 *
 * @param list       当前页数据
 * @param total      总条数
 * @param page       当前页码（从 1 开始）
 * @param pageSize   每页数量
 * @param totalPages 总页数（至少为 1）
 * @param <T>        列表元素类型
 */
public record PageDto<T>(List<T> list, long total, int page, int pageSize, int totalPages) {

    /**
     * 按当前页数据与总数构造分页结果。
     *
     * @param list     当前页数据
     * @param total    总条数
     * @param page     当前页码
     * @param pageSize 每页数量
     * @param <T>      元素类型
     * @return 分页结果
     */
    public static <T> PageDto<T> of(List<T> list, long total, int page, int pageSize) {
        int totalPages = (int) Math.max(1, (total + pageSize - 1) / pageSize);
        return new PageDto<>(list == null ? List.of() : List.copyOf(list), total, page, pageSize, totalPages);
    }
}
