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
 * 文件上传日志
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("sys_file_upload_log")
public class SysFileUploadLog extends BaseEntity {

    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 用户 ID */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID userId;

    /** 文件 ID，关联 sys_file.id */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID fileId;

    /** 上传来源标识，如 avatar / user_file / export */
    private String source;

    /** 上传 IP */
    private String uploadIp;

    /** 上传结果: success / failed */
    private String result;

    /** 失败原因 */
    private String failReason;
}
