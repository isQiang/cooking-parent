package com.cooking.media.dto;

/**
 * 媒体上传结果。
 *
 * @param url  完整可访问 URL（小程序 image / video 组件直接使用，也写入做菜记录媒体字段）
 * @param size 文件体积（字节）
 * @param type 文件类型：image / video
 */
public record MediaUploadDto(String url, long size, String type) {
}