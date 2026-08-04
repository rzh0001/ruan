package com.ruanzh.sys.entity;
import com.mybatisflex.annotation.Column;
import com.ruanzh.base.UuidBinaryTypeHandler;
import java.util.UUID;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ruanzh.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;

/**
 * 部门表 实体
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
@Schema(description = "部门表")
@Table("sys_dept")
public class SysDept extends BaseEntity {

    /**
     * 部门ID
     */
    @Id(keyType = KeyType.Generator, value = "uuidV7")
    @Schema(description = "部门ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID id;

    /**
     * 部门名称
     */
    @Schema(description = "部门名称")
    private String deptName;

    /**
     * 父部门ID：0表示顶级部门
     */
    @Schema(description = "父部门ID：0表示顶级部门")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID parentId;

    /**
     * 部门编码
     */
    @Schema(description = "部门编码")
    private String deptCode;

    /**
     * 部门层级：1为顶级
     */
    @Schema(description = "部门层级：1为顶级")
    private Integer deptLevel;

    /**
     * 部门路径：如：1,2,3
     */
    @Schema(description = "部门路径：如：1,2,3")
    private String deptPath;

    /**
     * 部门主管账户ID
     */
    @Schema(description = "部门主管账户ID")
    @Column(typeHandler = UuidBinaryTypeHandler.class)
    private UUID leaderAccountId;

    /**
     * 联系电话
     */
    @Schema(description = "联系电话")
    private String phone;

    /**
     * 邮箱
     */
    @Schema(description = "邮箱")
    private String email;

    /**
     * 状态：1正常，0停用
     */
    @Schema(description = "状态：1正常，0停用")
    private Integer status;

    /**
     * 显示顺序
     */
    @Schema(description = "显示顺序")
    private Integer sortOrder;

    /**
     * 是否需要更新子部门路径（transient，不持久化）
     * 当父部门变更时设为 true，updateSuccess 钩子中据此更新所有子部门路径
     */
    @JsonIgnore
    private transient boolean childrenPathNeedUpdate;

}
