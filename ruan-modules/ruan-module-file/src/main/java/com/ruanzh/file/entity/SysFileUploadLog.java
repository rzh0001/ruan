package com.ruanzh.file.entity;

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

    @Id(keyType = KeyType.Auto)
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 文件 ID，关联 sys_file.id */
    private Long fileId;

    /** 上传来源标识，如 avatar / user_file / export */
    private String source;

    /** 上传 IP */
    private String uploadIp;

    /** 上传结果: success / failed */
    private String result;

    /** 失败原因 */
    private String failReason;
}
