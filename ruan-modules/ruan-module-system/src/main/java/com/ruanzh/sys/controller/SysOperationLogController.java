package com.ruanzh.sys.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.mybatisflex.core.paginate.Page;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.base.BaseController;
import com.ruanzh.sys.entity.SysOperationLog;
import com.ruanzh.sys.entity.dto.SysOperationLogQueryDto;
import com.ruanzh.sys.service.SysOperationLogService;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * 操作审计日志管理控制层。
 *
 * <p>仅使用角色校验 {@code @SaCheckRole("admin")}，不引入任何新增权限码，
 * 保持 PermissionCodeContractTest 锁定的 96 码契约不变。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "操作审计日志管理接口")
@RequestMapping("/api/system/sys-operation-log")
@RequiredArgsConstructor
public class SysOperationLogController extends BaseController {

    private final SysOperationLogService sysOperationLogService;

    /**
     * 分页查询操作审计日志，支持按时间、操作人、模块筛选。
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询操作审计日志")
    @SaCheckRole("admin")
    public Result<Page<SysOperationLog>> page(
            @Valid @Parameter(description = "操作审计日志查询条件") SysOperationLogQueryDto queryDto) {
        return success(sysOperationLogService.pageQuery(queryDto));
    }

    /**
     * 按主键查询单条操作审计日志。
     */
    @GetMapping("/{id}")
    @Operation(summary = "按ID查询操作审计日志")
    @SaCheckRole("admin")
    public Result<SysOperationLog> getById(
            @PathVariable @Parameter(description = "操作审计日志ID") UUID id) {
        return success(sysOperationLogService.getEntityById(id));
    }

    /**
     * 按主键删除操作审计日志。删除行为本身也会被审计切面记录。
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "按ID删除操作审计日志")
    @SaCheckRole("admin")
    @OperationLog(module = "操作审计", action = "删除", description = "按ID删除操作审计日志", recordParams = false)
    public Result<Boolean> remove(
            @PathVariable @Parameter(description = "操作审计日志ID") UUID id) {
        return success(sysOperationLogService.deleteEntity(id));
    }

    /**
     * 批量删除操作审计日志。删除行为本身也会被审计切面记录。
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除操作审计日志")
    @SaCheckRole("admin")
    @OperationLog(module = "操作审计", action = "批量删除", description = "批量删除操作审计日志", recordParams = false)
    public Result<Boolean> removeBatch(
            @RequestBody @NotEmpty @Parameter(description = "操作审计日志ID列表") List<UUID> ids) {
        return success(sysOperationLogService.batchDeleteEntity(ids));
    }
}
