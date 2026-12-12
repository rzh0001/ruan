package com.ruanzh.file.entity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.mybatisflex.annotation.Column;
import com.ruanzh.base.UuidBinaryTypeHandler;
import java.util.UUID;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件存储配置
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("sys_file_config")
public class SysFileConfig extends BaseEntity {

    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 配置名称 */
    private String configName;

    /** 存储类型: local / minio / oss */
    private String storageType;

    /** 是否默认配置 */
    private Boolean isDefault;

    /** 状态: 0=禁用 1=启用 */
    private Integer status;

    // ===== 本地存储 =====
    /** 本地存储根路径 */
    private String basePath;

    // ===== MinIO =====
    private String endpoint;
    /** 访问密钥：仅服务端使用，禁止序列化到任何响应。 */
    @JsonIgnore
    private String accessKey;
    /** 秘密密钥：仅服务端使用，禁止序列化到任何响应。 */
    @JsonIgnore
    private String secretKey;
    private String bucket;
    private String region;

    // ===== 全局限制 =====
    /** 允许最大字节，0=不限制 */
    private Long maxFileSize;

    /** 允许的文件扩展名白名单，逗号分隔 */
    private String allowedExtensions;

    /** 是否生成缩略图 */
    private Boolean enableThumbnail;

    /** 缩略图最大宽度 */
    private Integer thumbnailWidth;

    /** 缩略图最大高度 */
    private Integer thumbnailHeight;
}
