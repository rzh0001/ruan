package com.ruanzh.common;

import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class LoginAccount {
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
     * 所属部门ID
     */
    private Long deptId;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 部门路径
     */
    private String deptPath;

    /**
     * 职位ID
     */
    private Long positionId;

    /**
     * 职位名称
     */
    private String positionName;

    /**
     * 职位级别
     */
    private Integer positionLevel;

    /**
     * 是否部门主管
     */
    private Boolean isDeptLeader;

    /**
     * 角色列表
     */
    private List<String> roles;

    /**
     * 权限列表
     */
    private Set<String> permissions;

    /**
     * 管辖的部门ID列表（包含本部门及下级部门）
     */
    private List<Long> managedDeptIds;
}
