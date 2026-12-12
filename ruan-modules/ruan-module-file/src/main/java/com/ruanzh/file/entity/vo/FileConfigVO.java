package com.ruanzh.file.entity.vo;

import com.ruanzh.file.entity.SysFileConfig;

import java.util.UUID;

/**
 * 文件存储配置的安全视图：显式排除 accessKey / secretKey 等敏感字段。
 *
 * @author ruanzh
 * @since 1.0
 */
public record FileConfigVO(
        UUID id,
        String configName,
        String storageType,
        Boolean isDefault,
        Integer status,
        String basePath,
        String endpoint,
        String bucket,
        String region,
        Long maxFileSize,
        String allowedExtensions,
        Boolean enableThumbnail,
        Integer thumbnailWidth,
        Integer thumbnailHeight
) {
    public static FileConfigVO from(SysFileConfig entity) {
        if (entity == null) {
            return null;
        }
        return new FileConfigVO(
                entity.getId(),
                entity.getConfigName(),
                entity.getStorageType(),
                entity.getIsDefault(),
                entity.getStatus(),
                entity.getBasePath(),
                entity.getEndpoint(),
                entity.getBucket(),
                entity.getRegion(),
                entity.getMaxFileSize(),
                entity.getAllowedExtensions(),
                entity.getEnableThumbnail(),
                entity.getThumbnailWidth(),
                entity.getThumbnailHeight()
        );
    }
}
