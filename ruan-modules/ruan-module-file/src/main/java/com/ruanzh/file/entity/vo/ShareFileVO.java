package com.ruanzh.file.entity.vo;
import java.util.UUID;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分享文件视图 — 合并 sys_file + sys_user_file_share
 * 用于公开分享预览页展示
 */
@Data
public class ShareFileVO {
    // ==================== 文件信息 ====================
    private UUID fileId;
    private String fileName;
    private Long fileSize;
    private String extension;
    private String mimeType;

    // ==================== 分享信息 ====================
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
}
