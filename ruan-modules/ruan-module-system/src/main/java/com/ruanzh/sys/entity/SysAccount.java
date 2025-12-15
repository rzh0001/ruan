package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 用户表 实体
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
@Schema(description = "用户表")
@Table("sys_account")
public class SysAccount extends BaseEntity {

    /**
     * 主键
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键")
    private Long id;

    /**
     * 登录账号
     */
    @Schema(description = "登录账号")
    private String loginName;

    /**
     * 密码
     */
    @Schema(description = "密码")
    private String password;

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
     * 所属部门ID
     */
    @Schema(description = "所属部门ID")
    private Long deptId;

    /**
     * 职位ID
     */
    @Schema(description = "职位ID")
    private Long positionId;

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

    /**
     * 判断是否为部门主管
     * 
     * @return true if 部门主管
     */
    public boolean isDeptLeader() {
        return Integer.valueOf(1).equals(this.isDeptLeader);
    }

    /**
     * 设置为部门主管
     */
    public void setAsDeptLeader() {
        this.isDeptLeader = 1;
    }

    /**
     * 取消部门主管身份
     */
    public void removeFromDeptLeader() {
        this.isDeptLeader = 0;
    }

    /**
     * 获取数据权限范围枚举
     * 
     * @return 数据权限范围枚举
     */
    public com.ruanzh.sys.enums.DataScopeEnum getDataScopeEnum() {
        return com.ruanzh.sys.enums.DataScopeEnum.valueOf(this.dataScope);
    }

    /**
     * 设置数据权限范围
     * 
     * @param dataScopeEnum 数据权限范围枚举
     */
    public void setDataScopeEnum(com.ruanzh.sys.enums.DataScopeEnum dataScopeEnum) {
        this.dataScope = dataScopeEnum != null ? dataScopeEnum.getValue() : null;
    }

    /**
     * 判断账户是否激活
     * 
     * @return true if 已激活
     */
    public boolean isActivated() {
        return this.activationDate != null;
    }

    /**
     * 判断激活链接是否过期
     * 
     * @return true if 过期
     */
    public boolean isActivationExpired() {
        return this.activationExpired != null && this.activationExpired.isBefore(LocalDateTime.now());
    }

}
