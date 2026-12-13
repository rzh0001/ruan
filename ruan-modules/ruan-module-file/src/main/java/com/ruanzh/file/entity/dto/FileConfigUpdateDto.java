package com.ruanzh.file.entity.dto;
import java.util.UUID;

import com.ruanzh.file.entity.SysFileConfig;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FileConfigUpdateDto {
    /** 更新目标配置ID，必填；配合 Controller 的 @Valid 让缺失 id 在进入业务前被拦截。 */
    @NotNull(message = "配置ID不能为空")
    private UUID id;
    private String configName;
    private String storageType;
    private Boolean isDefault;
    private Integer status;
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

    public SysFileConfig toEntity(SysFileConfig existing) {
        if (configName != null) existing.setConfigName(configName);
        if (storageType != null) existing.setStorageType(storageType);
        if (isDefault != null) existing.setIsDefault(isDefault);
        if (status != null) existing.setStatus(status);
        if (basePath != null) existing.setBasePath(basePath);
        if (endpoint != null) existing.setEndpoint(endpoint);
        if (accessKey != null) existing.setAccessKey(accessKey);
        if (secretKey != null) existing.setSecretKey(secretKey);
        if (bucket != null) existing.setBucket(bucket);
        if (region != null) existing.setRegion(region);
        if (maxFileSize != null) existing.setMaxFileSize(maxFileSize);
        if (allowedExtensions != null) existing.setAllowedExtensions(allowedExtensions);
        if (enableThumbnail != null) existing.setEnableThumbnail(enableThumbnail);
        if (thumbnailWidth != null) existing.setThumbnailWidth(thumbnailWidth);
        if (thumbnailHeight != null) existing.setThumbnailHeight(thumbnailHeight);
        return existing;
    }
}
