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

import java.time.LocalDateTime;

/**
 * 用户文件分享 — 用户主动将"我的文件"分享给他人
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("sys_user_file_share")
public class SysUserFileShare extends BaseEntity {

    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /** 用户文件 ID */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID userFileId;

    /** 文件 ID (冗余，方便公开访问查询) */
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID fileId;

    /** 分享码 */
    private String shareCode;

    /** 分享类型：1公开 2密码访问 */
    private Integer shareType;

    /** 访问密码（BCrypt 哈希存储，禁止明文；历史明文在首次校验成功后升级） */
    @JsonIgnore
    private String password;

    /** 过期时间 */
    private LocalDateTime expireAt;

    /** 下载次数限制（0=不限） */
    private Integer downloadLimit;

    /** 已下载次数 */
    private Integer downloadCount;

    /** 分享备注 */
    private String remark;

    /** 分享人昵称 */
    private String sharerNickname;

    /** 状态：1有效 0已撤销 */
    private Integer status;
}
