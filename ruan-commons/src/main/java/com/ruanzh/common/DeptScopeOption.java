package com.ruanzh.common;

import lombok.Data;

import java.util.UUID;

/**
 * 会话可切换部门选项。
 *
 * <p>登录时随 {@link LoginAccount#getAvailableDepts()} 一并返回，供前端渲染部门切换器；
 * 切换部门后由 AuthService 依据选中部门重算数据权限并写回会话。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
public class DeptScopeOption implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    /** 部门ID */
    private UUID deptId;

    /** 部门名称 */
    private String deptName;

    /** 该部门下担任的职位ID（可空） */
    private UUID positionId;

    /** 该部门下担任的职位名称（可空） */
    private String positionName;

    /** 该部门配置的数据范围覆盖（可空，继承角色/职位） */
    private Integer dataScope;

    /** 是否主部门 */
    private Boolean primary;

    /** 是否为当前会话选中的部门 */
    private Boolean current;
}
