package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;
import java.time.LocalDateTime;

import java.io.Serial;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 用户表 实体类。
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Table("sys_account")
public class Account extends BaseEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 登录账号
     */
    private String loginName;

    /**
     * 密码
     */
    private String password;

    /**
     * 账户类型
     */
    private Integer accountType;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 手机电话
     */
    private String mobile;

    /**
     * 邮件
     */
    private String email;

    /**
     * 账户头像
     */
    private String avatar;

    /**
     * 数据权限类型
     */
    private Integer dataScope;

    /**
     * 数据状态
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 激活链接
     */
    private String activationToken;

    /**
     * 过期时间
     */
    private LocalDateTime activationExpired;

}
