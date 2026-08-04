package com.ruanzh.sys.entity;
import com.mybatisflex.annotation.Column;
import com.ruanzh.base.UuidBinaryTypeHandler;
import java.util.UUID;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 登录日志表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "登录日志表")
@Table("sys_login_log")
public class SysLoginLog extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 账号ID
     */
    @Schema(description = "账号ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID accountId;

    /**
     * 登录账号
     */
    @Schema(description = "登录账号")
    private String loginName;

    /**
     * 登录IP
     */
    @Schema(description = "登录IP")
    private String loginIp;

    /**
     * 登录时间
     */
    @Schema(description = "登录时间")
    private LocalDateTime loginTime;

    /**
     * 登录状态
     */
    @Schema(description = "登录状态")
    private Integer status;

    /**
     * 描述信息
     */
    @Schema(description = "描述信息")
    private String message;

    /**
     * 用户代理
     */
    @Schema(description = "用户代理")
    private String userAgent;

}