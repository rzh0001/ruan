package com.ruanzh.sys.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * SysAccountUpdateDto 用户更新请求体
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysAccountUpdateDto(
        /* 主键 */
        @NotNull
        @Schema(description = "主键")
        Long id,
        /* 登录账号 */
        @NotBlank
        @Size(max = 64)
        @Schema(description = "登录账号")
        String loginName,
        /* 密码 */
        @Size(max = 128)
        @Schema(description = "密码")
        String password,
        /* 账户类型 */
        @NotNull
        @Schema(description = "账户类型")
        Integer accountType,
        /* 昵称 */
        @Size(max = 128)
        @Schema(description = "昵称")
        String nickname,
        /* 手机电话 */
        @Size(max = 32)
        @Schema(description = "手机电话")
        String mobile,
        /* 邮件 */
        @Size(max = 64)
        @Schema(description = "邮件")
        String email,
        /* 账户头像 */
        @Size(max = 256)
        @Schema(description = "账户头像")
        String avatar,
        /* 数据权限类型 */
        @Schema(description = "数据权限类型")
        Integer dataScope,
        /* 数据状态 */
        @NotNull
        @Schema(description = "数据状态")
        Integer status,
        /* 备注 */
        @Size(max = 255)
        @Schema(description = "备注")
        String remark,
        /* 激活链接 */
        @Size(max = 64)
        @Schema(description = "激活链接")
        String activationToken,
        /* 过期时间 */
        @Schema(description = "过期时间")
        LocalDateTime activationExpired,
        /* 激活时间 */
        @Schema(description = "激活时间")
        LocalDateTime activationDate,
        /* 所属部门ID */
        @Schema(description = "所属部门ID")
        Long deptId,
        /* 职位ID */
        @Schema(description = "职位ID")
        Long positionId,
        /* 真实姓名 */
        @Size(max = 50)
        @Schema(description = "真实姓名")
        String realName,
        /* 是否部门主管：1是，0否 */
        @Schema(description = "是否部门主管：1是，0否")
        Integer isDeptLeader,
        /* 乐观锁版本号 */
        @NotNull
        @Schema(description = "乐观锁版本号")
        Long version
) {
    
    /**
     * 转换为实体对象
     * 
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return SysAccount实体
     */
    public com.ruanzh.sys.entity.SysAccount toEntity(com.ruanzh.sys.entity.SysAccount existingEntity) {
        existingEntity.setId(this.id);
        existingEntity.setLoginName(this.loginName);
        existingEntity.setPassword(this.password);
        existingEntity.setAccountType(this.accountType);
        existingEntity.setNickname(this.nickname);
        existingEntity.setMobile(this.mobile);
        existingEntity.setEmail(this.email);
        existingEntity.setAvatar(this.avatar);
        existingEntity.setDataScope(this.dataScope);
        existingEntity.setStatus(this.status);
        existingEntity.setRemark(this.remark);
        existingEntity.setActivationToken(this.activationToken);
        existingEntity.setActivationExpired(this.activationExpired);
        existingEntity.setActivationDate(this.activationDate);
        existingEntity.setDeptId(this.deptId);
        existingEntity.setPositionId(this.positionId);
        existingEntity.setRealName(this.realName);
        existingEntity.setIsDeptLeader(this.isDeptLeader);
        existingEntity.setVersion(this.version);
        return existingEntity;
    }
}