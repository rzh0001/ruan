package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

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
    @Id(keyType = KeyType.Auto)
    @Schema(description = "部门ID")
    private Long id;

    /**
     * 部门名称
     */
    @Schema(description = "部门名称")
    private String deptName;

    /**
     * 父部门ID，0表示顶级部门
     */
    @Schema(description = "父部门ID，0表示顶级部门")
    private Long parentId;

    /**
     * 部门编码
     */
    @Schema(description = "部门编码")
    private String deptCode;

    /**
     * 部门层级，1为顶级
     */
    @Schema(description = "部门层级，1为顶级")
    private Integer deptLevel;

    /**
     * 部门路径，如：1,2,3
     */
    @Schema(description = "部门路径，如：1,2,3")
    private String deptPath;

    /**
     * 部门主管用户ID
     */
    @Schema(description = "部门主管用户ID")
    private Long leaderUserId;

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
     * 计算部门层级
     * 根据父部门ID计算当前部门的层级
     * 
     * @param parentDept 父部门
     * @return 计算后的层级
     */
    public Integer calculateLevel(SysDept parentDept) {
        if (parentDept == null || parentDept.getId() == null || parentDept.getId().equals(0L)) {
            return 1; // 顶级部门
        }
        return parentDept.getDeptLevel() + 1;
    }

    /**
     * 计算部门路径
     * 根据父部门路径计算当前部门的完整路径
     * 
     * @param parentDept 父部门
     * @return 计算后的路径
     */
    public String calculatePath(SysDept parentDept) {
        if (parentDept == null || parentDept.getId() == null || parentDept.getId().equals(0L)) {
            return String.valueOf(this.id); // 顶级部门路径就是自己的ID
        }
        return parentDept.getDeptPath() + "," + this.id;
    }

    /**
     * 判断是否为顶级部门
     * 
     * @return true if 顶级部门
     */
    public boolean isTopLevel() {
        return this.parentId == null || this.parentId.equals(0L);
    }

    /**
     * 判断是否为指定部门的子部门
     * 
     * @param targetDeptId 目标部门ID
     * @return true if 是子部门
     */
    public boolean isChildOf(Long targetDeptId) {
        if (targetDeptId == null || this.deptPath == null) {
            return false;
        }
        String[] pathIds = this.deptPath.split(",");
        for (String pathId : pathIds) {
            if (targetDeptId.toString().equals(pathId.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取所有上级部门ID列表
     * 
     * @return 上级部门ID列表
     */
    public java.util.List<Long> getParentDeptIds() {
        java.util.List<Long> parentIds = new java.util.ArrayList<>();
        if (this.deptPath != null && !this.deptPath.isEmpty()) {
            String[] pathIds = this.deptPath.split(",");
            for (String pathId : pathIds) {
                try {
                    Long id = Long.valueOf(pathId.trim());
                    if (!id.equals(this.id)) { // 排除自己
                        parentIds.add(id);
                    }
                } catch (NumberFormatException e) {
                    // 忽略无效的ID
                }
            }
        }
        return parentIds;
    }

}
