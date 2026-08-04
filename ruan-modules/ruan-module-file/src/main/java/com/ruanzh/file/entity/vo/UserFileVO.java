package com.ruanzh.file.entity.vo;
import java.util.UUID;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户文件视图 — 合并 sys_user_file + sys_file
 */
@Data
public class UserFileVO {
    /** sys_user_file.id */
    private UUID userFileId;
    /** sys_file.id */
    private UUID fileId;
    /** 所属文件夹 ID */
    private UUID folderId;
    /** 用户侧文件名 */
    private String fileName;
    /** 文件大小 */
    private Long fileSize;
    /** 文件扩展名 */
    private String extension;
    /** MIME 类型 */
    private String mimeType;
    /** 是否收藏 */
    private Boolean isFavorite;
    /** 是否公开文件 */
    private Boolean isPublic;
    /** 是否已分享（有活跃分享链接） */
    private Boolean isShared;
    /** 上传时间 */
    private LocalDateTime created;
}
