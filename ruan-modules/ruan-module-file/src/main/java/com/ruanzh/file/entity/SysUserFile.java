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

import java.time.LocalDateTime;

/**
 * 用户文件关联 - "我的文件"业务表
 * 用户侧对文件的重命名、收藏、软删除等在此表维护
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("sys_user_file")
public class SysUserFile extends BaseEntity {

    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 用户 ID */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID userId;

    /** 文件 ID，关联 sys_file.id */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID fileId;

    /** 所属文件夹 ID（0=未分类） */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID folderId;

    /** 用户侧文件名（可重命名，不影响原始文件名） */
    private String fileName;

    /** 是否收藏 */
    private Boolean isFavorite;

    /** 软删除时间，null=未删除 */
    private LocalDateTime deletedAt;
}
