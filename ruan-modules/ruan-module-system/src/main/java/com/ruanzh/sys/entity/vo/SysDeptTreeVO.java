package com.ruanzh.sys.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;

/**
 * SysDeptTreeVO 部门表树形视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Schema(description = "SysDeptTreeVO 部门表树形视图对象")
public class SysDeptTreeVO {

    /**
     * 部门ID
     */
    @Schema(description = "部门ID")
    private UUID id;

    /**
     * 部门名称
     */
    @Schema(description = "部门名称")
    private String deptName;

    /**
     * 父部门ID
     */
    @Schema(description = "父部门ID")
    private UUID parentId;

    /**
     * 父部门名称
     */
    @Schema(description = "父部门名称")
    private String parentName;

    /**
     * 部门编码
     */
    @Schema(description = "部门编码")
    private String deptCode;

    /**
     * 部门层级
     */
    @Schema(description = "部门层级")
    private Integer deptLevel;

    /**
     * 部门路径
     */
    @Schema(description = "部门路径")
    private String deptPath;

    /**
     * 部门主管账户ID
     */
    @Schema(description = "部门主管账户ID")
    private UUID leaderAccountId;

    /**
     * 部门主管名称
     */
    @Schema(description = "部门主管名称")
    private String leaderName;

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
     * 状态
     */
    @Schema(description = "状态")
    private Integer status;

    /**
     * 显示顺序
     */
    @Schema(description = "显示顺序")
    private Integer sortOrder;

    /**
     * 子节点列表
     */
    @Schema(description = "子节点列表")
    private List<SysDeptTreeVO> children;
}
