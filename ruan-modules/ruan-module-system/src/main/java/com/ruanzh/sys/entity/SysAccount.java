package com.ruanzh.sys.entity;
import com.mybatisflex.annotation.Column;
import com.ruanzh.base.UuidBinaryTypeHandler;
import java.util.UUID;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 账户 实体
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
@Schema(description = "账户")
@Table("sys_account")
public class SysAccount extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 登录账号
     */
    @Schema(description = "登录账号")
    private String loginName;

    /**
     * 密码
     */
    @JsonIgnore
    @Schema(description = "密码", hidden = true)
    private String password;

    /**
     * 密码最后修改时间（用于密码过期策略 security.password.expire.days）
     */
    @Schema(description = "密码最后修改时间")
    private LocalDateTime pwdUpdateTime;

    /**
     * 账户类型
     */
    @Schema(description = "账户类型")
    private Integer accountType;

    /**
     * 昵称
     */
    @Schema(description = "昵称")
    private String nickname;

    /**
     * 手机电话
     */
    @Schema(description = "手机电话")
    private String mobile;

    /**
     * 邮件
     */
    @Schema(description = "邮件")
    private String email;

    /**
     * 账户头像
     */
    @Schema(description = "账户头像")
    private String avatar;

    /**
     * 数据权限类型
     */
    @Schema(description = "数据权限类型")
    private Integer dataScope;

    /**
     * 数据状态
     */
    @Schema(description = "数据状态")
    private Integer status;

    /**
     * 备注
     */
    @Schema(description = "备注")
    private String remark;

    /**
     * 激活链接
     */
    @Schema(description = "激活链接")
    private String activationToken;

    /**
     * 过期时间
     */
    @Schema(description = "过期时间")
    private LocalDateTime activationExpired;

    /**
     * 激活时间
     */
    @Schema(description = "激活时间")
    private LocalDateTime activationDate;

    /**
     * 是否必须修改密码（出厂超管/重置密码后置 true，改密成功后置 false）。
     * 列 must_change_password 为 NOT NULL DEFAULT 0；实体默认 false，避免新注册/新建账户 insert 时该列为 NULL。
     */
    @Schema(description = "是否必须修改密码")
    private Boolean mustChangePassword = false;

    /**
     * 所属部门ID
     */
    @Schema(description = "所属部门ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID deptId;

    /**
     * 职位ID
     */
    @Schema(description = "职位ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID positionId;

    /**
     * 真实姓名
     */
    @Schema(description = "真实姓名")
    private String realName;

    /**
     * 是否部门主管：1是，0否
     */
    @Schema(description = "是否部门主管：1是，0否")
    private Integer isDeptLeader;

}
