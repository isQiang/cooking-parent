package com.cooking.media.service;

import com.cooking.common.exception.BusinessException;
import com.cooking.media.dto.MediaUploadDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 媒体上传服务（小程序 services/media.ts 的 TODO 后端对接）：
 * 图片 ≤ 10MB（jpg/jpeg/png/gif/webp），视频 ≤ 50MB（mp4/mov），
 * 落盘到 cooking.upload.dir（按 yyyyMM 分目录、UUID 命名），
 * 返回 cooking.upload.url-prefix 拼出的完整可访问 URL。
 */
@Service
public class MediaService {
    /** 图片体积上限：10MB */
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    /** 视频体积上限：50MB（与小程序 MAX_VIDEO_BYTES 一致） */
    private static final long MAX_VIDEO_BYTES = 50L * 1024 * 1024;
    /** 图片扩展名白名单 */
    private static final Set<String> IMAGE_EXTS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    /** 视频扩展名白名单 */
    private static final Set<String> VIDEO_EXTS = Set.of("mp4", "mov");
    /** 按月分目录的格式 */
    private static final DateTimeFormatter MONTH_DIR = DateTimeFormatter.ofPattern("yyyyMM");

    /** 上传文件落盘根目录（绝对路径） */
    private final Path uploadDir;
    /** 返回 URL 的前缀（不含尾部斜杠） */
    private final String urlPrefix;

    public MediaService(@Value("${cooking.upload.dir:./uploads}") String dir,
                        @Value("${cooking.upload.url-prefix:http://localhost:8080/uploads}") String urlPrefix) {
        this.uploadDir = Paths.get(dir).toAbsolutePath().normalize();
        this.urlPrefix = urlPrefix.endsWith("/") ? urlPrefix.substring(0, urlPrefix.length() - 1) : urlPrefix;
    }

    /**
     * 上传单个媒体文件：校验类型与体积 → UUID 重命名落盘 → 返回完整 URL。
     *
     * @param file 上传的文件（multipart 字段名 file）
     * @param type 类型：image（默认）/ video
     * @return 上传结果（url / size / type）
     * @throws BusinessException 400 文件为空 / 类型不符 / 超出体积；500 落盘失败
     */
    public MediaUploadDto upload(MultipartFile file, String type) {
        if (file == null || file.isEmpty()) throw new BusinessException(400, "请选择要上传的文件");
        String kind = "video".equals(type) ? "video" : "image";
        long size = file.getSize();
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);

        if ("video".equals(kind)) {
            if (size > MAX_VIDEO_BYTES) throw new BusinessException(400, "视频不能超过 50MB");
            if (!contentType.startsWith("video/")) throw new BusinessException(400, "仅支持视频文件");
        } else {
            if (size > MAX_IMAGE_BYTES) throw new BusinessException(400, "图片不能超过 10MB");
            if (!contentType.startsWith("image/")) throw new BusinessException(400, "仅支持图片文件");
        }

        String ext = extensionOf(file.getOriginalFilename(), kind);
        String subDir = MONTH_DIR.format(LocalDate.now());
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Path targetDir = uploadDir.resolve(subDir);
            Files.createDirectories(targetDir);
            file.transferTo(targetDir.resolve(filename));
        } catch (IOException e) {
            throw new BusinessException(500, "文件保存失败，请重试");
        }
        return new MediaUploadDto(urlPrefix + "/" + subDir + "/" + filename, size, kind);
    }

    /**
     * 扩展名白名单兜底：非法 / 缺失时按类型给默认扩展名，避免落盘可执行文件。
     *
     * @param originalFilename 原始文件名
     * @param kind             类型 image / video
     * @return 合法扩展名（不含点）
     */
    private static String extensionOf(String originalFilename, String kind) {
        String ext = "";
        if (originalFilename != null && originalFilename.lastIndexOf('.') >= 0) {
            ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        }
        Set<String> allowed = "video".equals(kind) ? VIDEO_EXTS : IMAGE_EXTS;
        if (allowed.contains(ext)) return ext;
        return "video".equals(kind) ? "mp4" : "jpg";
    }
}