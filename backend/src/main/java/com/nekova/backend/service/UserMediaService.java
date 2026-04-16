package com.nekova.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class UserMediaService {

    private static final Logger log = LoggerFactory.getLogger(UserMediaService.class);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    @Value("${app.media.upload-root:./uploads}")
    private String uploadRoot;

    @Value("${app.media.public-base-url:/uploads/user-media}")
    private String publicBaseUrl;

    @Value("${app.media.max-image-size-mb:8}")
    private int maxImageSizeMb;

    public String uploadUserImage(Long userId, MultipartFile file, String type) {
        validateImage(file);
        String normalizedType = normalizeType(type);
        String extension = resolveExtension(file.getOriginalFilename());

        Path userDir = Paths.get(uploadRoot, "user-media", String.valueOf(userId));
        try {
            Files.createDirectories(userDir);
        } catch (IOException e) {
            throw new RuntimeException("创建上传目录失败", e);
        }

        String fileName = buildFileName(normalizedType, extension);
        Path target = userDir.resolve(fileName);

        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("保存图片失败", e);
        }

        return String.format("%s/%d/%s", publicBaseUrl, userId, fileName);
    }

    public void deletePostImages(Long userId, List<String> imageUrls) {
        if (userId == null || imageUrls == null || imageUrls.isEmpty()) {
            return;
        }

        for (String url : imageUrls) {
            Path target = resolveLocalMediaPath(url);
            if (target == null || !isDeletablePostImage(target, userId)) {
                continue;
            }
            try {
                Files.deleteIfExists(target);
            } catch (IOException ex) {
                log.warn("删除帖子图片失败: {}", target, ex);
            }
        }
    }

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("图片不能为空");
        }

        long maxBytes = (long) maxImageSizeMb * 1024 * 1024;
        if (file.getSize() > maxBytes) {
            throw new RuntimeException("图片大小超过限制: " + maxImageSizeMb + "MB");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new RuntimeException("仅支持图片文件上传");
        }

        resolveExtension(file.getOriginalFilename());
    }

    private String normalizeType(String type) {
        String normalized = (type == null ? "" : type.trim().toLowerCase(Locale.ROOT));
        if (!"avatar".equals(normalized) && !"cover".equals(normalized) && !"post".equals(normalized)) {
            throw new RuntimeException("type 仅支持 avatar、cover 或 post");
        }
        return normalized;
    }

    private Path resolveLocalMediaPath(String url) {
        if (url == null || url.trim().isEmpty()) {
            return null;
        }
        String path = url.trim();
        if (path.startsWith("http://") || path.startsWith("https://")) {
            try {
                path = URI.create(path).getPath();
            } catch (Exception e) {
                return null;
            }
        }

        String normalized = path.replace('\\', '/');
        String marker = "/uploads/user-media/";
        int markerIndex = normalized.indexOf(marker);
        if (markerIndex < 0) {
            return null;
        }

        String relative = normalized.substring(markerIndex + marker.length());
        if (relative.isEmpty()) {
            return null;
        }

        Path userMediaRoot = Paths.get(uploadRoot, "user-media").toAbsolutePath().normalize();
        Path target = userMediaRoot.resolve(relative).normalize();
        return target.startsWith(userMediaRoot) ? target : null;
    }

    private boolean isDeletablePostImage(Path path, Long userId) {
        Path userMediaRoot = Paths.get(uploadRoot, "user-media").toAbsolutePath().normalize();
        if (!path.startsWith(userMediaRoot)) {
            return false;
        }
        Path relative;
        try {
            relative = userMediaRoot.relativize(path);
        } catch (Exception e) {
            return false;
        }
        if (relative.getNameCount() < 2) {
            return false;
        }

        String ownerFolder = relative.getName(0).toString();
        String fileName = relative.getFileName().toString().toLowerCase(Locale.ROOT);
        return Objects.equals(ownerFolder, String.valueOf(userId))
                && fileName.startsWith("post_")
                && hasAllowedExtension(fileName);
    }

    private boolean hasAllowedExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return false;
        }
        String ext = fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        return ALLOWED_EXTENSIONS.contains(ext);
    }

    private String resolveExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            throw new RuntimeException("文件后缀不合法");
        }
        String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new RuntimeException("仅支持 jpg/jpeg/png/webp 格式");
        }
        return ext;
    }

    private String buildFileName(String type, String extension) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String randomSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        return String.format("%s_%s_%s.%s", type, timestamp, randomSuffix, extension);
    }
}

