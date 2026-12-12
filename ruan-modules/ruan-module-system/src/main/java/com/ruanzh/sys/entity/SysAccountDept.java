package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.base.UuidBinaryTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.UUID;

/**
 * 账户-部门关联表实体（多部门数据权限）。
 *
 * <p>一个账户可挂多个部门，每个部门独立携带职位与数据范围覆盖。登录/切换部门时
 * 以「角色能级 + 当前部门上下文」合并出最终生效的数据范围。</p>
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
@Schema(description = "账户-部门关联表")
@Table("sys_account_dept")
public class SysAccountDept extends BaseEntity {

    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "主键(UUID v7)")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    @Schema(description = "账户ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID accountId;

    @Schema(description = "部门ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID deptId;

    @Schema(description = "在该部门担任的职位ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID positionId;

    @Schema(description = "该部门数据权限覆盖：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=继承")
    private Integer dataScope;

    @Schema(description = "是否主部门：1是，0否")
    private Integer isPrimary;

    @Schema(description = "状态：1正常，0停用")
    private Integer status;
}
