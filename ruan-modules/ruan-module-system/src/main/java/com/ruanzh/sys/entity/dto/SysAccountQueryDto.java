package com.ruanzh.sys.entity.dto;

import com.ruanzh.web.query.BaseQueryDto;
import com.ruanzh.web.query.QueryStrategy;
import com.ruanzh.web.query.annotation.QueryConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SysAccountQueryDto 系统账户查询参数
 * 使用统一的 QueryConfig 注解
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "系统账户查询参数")
public class SysAccountQueryDto extends BaseQueryDto {
    
    /** 登录账号 - 模糊查询 */
    @QueryConfig(strategy = QueryStrategy.LIKE)
    @Size(max = 64, message = "登录账号长度不能超过64")
    @Schema(description = "登录账号")
    private String loginName;
    
    /** 昵称 - 模糊查询 */
    @QueryConfig(strategy = QueryStrategy.LIKE)
    @Size(max = 128, message = "昵称长度不能超过128")
    @Schema(description = "昵称")
    private String nickname;
    
    /** 真实姓名 - 模糊查询 */
    @QueryConfig(strategy = QueryStrategy.LIKE)
    @Size(max = 50, message = "真实姓名长度不能超过50")
    @Schema(description = "真实姓名")
    private String realName;
    
    /** 邮箱 - 模糊查询 */
    @QueryConfig(strategy = QueryStrategy.LIKE)
    @Email(message = "邮箱格式不正确")
    @Schema(description = "邮箱")
    private String email;
    
    /** 账户状态 - 智能范围查询 */
    @QueryConfig(strategy = QueryStrategy.RANGE)
    @Schema(description = "账户状态: 单值=精确查询, 多值=IN查询")
    private List<Integer> status;
    
    /** 部门ID - 智能范围查询 */
    @QueryConfig(strategy = QueryStrategy.RANGE)
    @Schema(description = "部门ID: 单值=精确查询, 多值=IN查询")
    private List<Long> deptId;
    
    /** 创建时间 - 智能区间查询 */
    @QueryConfig(strategy = QueryStrategy.BETWEEN)
    @Schema(description = "创建时间: [start,end]=BETWEEN, [start,null]=>=, [null,end]=<=")
    private List<LocalDateTime> created;
    
    /** 更新时间 - 智能区间查询 */
    @QueryConfig(strategy = QueryStrategy.BETWEEN)
    @Schema(description = "更新时间范围")
    private List<LocalDateTime> updated;
    
    /** 是否有邮箱 - 非空查询 */
    @QueryConfig(strategy = QueryStrategy.IS_NOT_NULL, field = "email")
    @Schema(description = "是否有邮箱")
    private Boolean hasEmail;
    
    /** 是否已删除 - 空值查询 */
    @QueryConfig(strategy = QueryStrategy.IS_NULL, field = "deletedAt")
    @Schema(description = "是否已删除")
    private Boolean isDeleted;
}