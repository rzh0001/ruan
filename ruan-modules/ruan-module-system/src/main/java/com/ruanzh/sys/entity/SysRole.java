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
 * 角色表 实体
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
@Schema(description = "角色表")
@Table("sys_role")
public class SysRole extends BaseEntity {

    /**
     * 角色ID
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "角色ID")
    private Long id;

    /**
     * 角色名称
     */
    @Schema(description = "角色名称")
    private String roleName;

    /**
     * 角色编码
     */
    @Schema(description = "角色编码")
    private String roleCode;

    /**
     * 角色描述
     */
    @Schema(description = "角色描述")
    private String description;

    /**
     * 数据权限范围：1全部，2本部门及下级，3本部门，4仅本人
     */
    @Schema(description = "数据权限范围：1全部，2本部门及下级，3本部门，4仅本人")
    private Integer dataScope;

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
     * 判断是否有全部数据权限
     * 
     * @return true if 有全部数据权限
     */
    public boolean hasAllDataScope() {
        return com.ruanzh.sys.enums.DataScopeEnum.ALL.getValue().equals(this.dataScope);
    }

    /**
     * 判断是否有部门及下级数据权限
     * 
     * @return true if 有部门及下级数据权限
     */
    public boolean hasDeptAndChildDataScope() {
        return com.ruanzh.sys.enums.DataScopeEnum.DEPT_AND_CHILD.getValue().equals(this.dataScope);
    }

    /**
     * 判断是否只有本部门数据权限
     * 
     * @return true if 只有本部门数据权限
     */
    public boolean hasDeptOnlyDataScope() {
        return com.ruanzh.sys.enums.DataScopeEnum.DEPT_ONLY.getValue().equals(this.dataScope);
    }

    /**
     * 判断是否只有个人数据权限
     * 
     * @return true if 只有个人数据权限
     */
    public boolean hasSelfOnlyDataScope() {
        return com.ruanzh.sys.enums.DataScopeEnum.SELF_ONLY.getValue().equals(this.dataScope);
    }

    /**
     * 判断是否为自定义数据权限
     * 
     * @return true if 自定义数据权限
     */
    public boolean hasCustomDataScope() {
        return com.ruanzh.sys.enums.DataScopeEnum.CUSTOM.getValue().equals(this.dataScope);
    }

}
