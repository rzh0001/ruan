package com.ruanzh.sys.entity.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户信息响应DTO
 * 用于返回当前登录用户的详细信息
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
public class UserInfoRes {

    /** 用户ID */
    private Long id;

    /** 登录名 */
    private String loginName;

    /** 昵称 */
    private String nickname;

    /** 邮箱 */
    private String email;

    /** 头像URL */
    private String avatar;

    /** 角色列表 */
    private List<String> roles;

    /** 权限列表 */
    private List<String> permissions;

    /** 最后登录时间 */
    private LocalDateTime lastLoginTime;

    /** 最后登录IP */
    private String lastLoginIp;

    /** 部门ID */
    private Long deptId;

    /** 部门名称 */
    private String deptName;

    /** 职位ID */
    private Long positionId;

    /** 职位名称 */
    private String positionName;
}