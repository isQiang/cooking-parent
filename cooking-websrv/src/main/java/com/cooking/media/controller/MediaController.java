package com.cooking.media.controller;

import com.cooking.base.session.RequireLogin;
import com.cooking.base.session.RequirePermission;
import com.cooking.common.api.ApiResponse;
import com.cooking.media.dto.MediaUploadDto;
import com.cooking.media.service.MediaService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 媒体上传接口（需登录），对接小程序 services/media.ts 的 TODO：
 * wx.uploadFile({ url: API_BASE_URL + '/api/v1/media/upload', filePath, name: 'file', formData: { type }, header: { Authorization } })
 * 返回的 url 可直接用于 image / video 组件与做菜记录字段。
 */
@RestController
@RequestMapping("/api/v1/media")
@RequireLogin
public class MediaController {
    private final MediaService media;

    public MediaController(MediaService media) {
        this.media = media;
    }

    /**
     * 上传单个媒体文件。
     * POST /api/v1/media/upload（multipart/form-data）。
     * 图片 ≤10MB（jpg/jpeg/png/gif/webp），视频 ≤50MB（mp4/mov）。
     *
     * @param file 文件（表单字段名 file）
     * @param type 类型：image（默认，配菜图 / 流程图 / 头像）/ video（流程视频）
     * @return 上传结果 { url, size, type }；400 类型不符 / 超出体积
     */
    @RequirePermission("media:upload")
    @PostMapping("/upload")
    public ApiResponse<MediaUploadDto> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(value = "type", defaultValue = "image") String type) {
        return ApiResponse.ok(media.upload(file, type));
    }
}