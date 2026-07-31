package com.ruanzh.file.entity.dto;

import com.ruanzh.file.entity.SysFileConfig;
import lombok.Data;

@Data
public class FileConfigCreateDto {
    private String configName;
    private String storageType;
    private Boolean isDefault;
    private String basePath;
    private String endpoint;
    private String accessKey;
    private String secretKey;
    private String bucket;
    private String region;
    private Long maxFileSize;
    private String allowedExtensions;
    private Boolean enableThumbnail;
    private Integer thumbnailWidth;
    private Integer thumbnailHeight;

    public SysFileConfig toEntity() {
        SysFileConfig config = new SysFileConfig();
        config.setConfigName(configName);
        config.setStorageType(storageType);
        config.setIsDefault(isDefault != null && isDefault);
        config.setStatus(1);
        config.setBasePath(basePath);
        config.setEndpoint(endpoint);
        config.setAccessKey(accessKey);
        config.setSecretKey(secretKey);
        config.setBucket(bucket);
        config.setRegion(region);
        config.setMaxFileSize(maxFileSize != null ? maxFileSize : 0L);
        config.setAllowedExtensions(allowedExtensions);
        config.setEnableThumbnail(enableThumbnail != null && enableThumbnail);
        config.setThumbnailWidth(thumbnailWidth != null ? thumbnailWidth : 300);
        config.setThumbnailHeight(thumbnailHeight != null ? thumbnailHeight : 300);
        return config;
    }
}
