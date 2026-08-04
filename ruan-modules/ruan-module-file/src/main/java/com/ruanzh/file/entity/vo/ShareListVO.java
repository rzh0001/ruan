package com.ruanzh.file.entity.vo;
import java.util.UUID;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分享列表视图 — 合并 sys_user_file_share + sys_file
 * 用于"我的分享"列表展示
 */
@Data
public class ShareListVO {
    /** 分享 ID */
    private UUID id;
    /** 文件 ID */
    private UUID fileId;
    /** 文件名称 */
    private String fileName;
    /** 文件大小（字节） */
    private Long fileSize;
    /** 扩展名 */
    private String extension;
    /** MIME 类型 */
    private String mimeType;
    /** 分享类型 1公开 2密码 */
    private Integer shareType;
    /** 分享码 */
    private String shareCode;
    /** 过期时间 */
    private LocalDateTime expireAt;
    /** 下载次数限制 */
    private Integer downloadLimit;
    /** 已下载次数 */
    private Integer downloadCount;

    /** 分享人昵称 */
    private String sharerNickname;

    /** 分享备注 */
    private String remark;

    /** 状态：1有效 0已撤销 */
    private Integer status;
    /** 创建时间 */
    private LocalDateTime created;
}
