package com.ruanzh.file.entity;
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
 * 文件存储记录 - 只关注存储本身，不包含业务语义
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("sys_file")
public class SysFile extends BaseEntity {

    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 原始文件名 */
    private String fileName;

    /** 存储相对路径 */
    private String filePath;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 文件 MD5，系统级去重 */
    private String fileMd5;

    /** MIME 类型 */
    private String mimeType;

    /** 文件扩展名 */
    private String extension;

    /** 存储配置 ID */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID storageConfigId;

    /** 访问 URL */
    private String url;

    /** 引用计数，为 0 时可清理物理文件 */
    private Integer refCount;

    /** 是否公开访问（管理员标记，免登录可下载/预览） */
    private Boolean isPublic;
}
