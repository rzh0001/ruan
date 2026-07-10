package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysAccountCreateDto;
import com.ruanzh.sys.entity.dto.SysAccountUpdateDto;
import com.ruanzh.sys.entity.dto.SysAccountQueryDto;
import jakarta.validation.Valid;

/**
 * 账户管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "账户管理接口")
@RequestMapping("/api/sysAccount")
@RequiredArgsConstructor
public class SysAccountController {

    private final SysAccountService sysAccountService;
    private final SysAccountBizService sysAccountBizService;

    /**
     * 创建账户
     *
     * @param createDto 账户创建参数
     * @return 创建的账户
     */
    @PostMapping
    @Operation(summary = "创建账户")
    public Result<SysAccount> create(@Valid @RequestBody @Parameter(description = "账户创建参数")SysAccountCreateDto createDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysAccount sysAccount = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        SysAccount result = sysAccountService.createEntity(sysAccount);
        return Result.success(result);
    }

    /**
     * 删除账户
     *
     * @param id 账户ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除账户")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "账户ID") Long id) {
        boolean success = sysAccountService.deleteEntity(id);
        return Result.success(success);
    }

    /**
     * 批量删除账户
     *
     * @param ids 账户ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除账户")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "账户ID列表") List<Long> ids) {
        boolean success = sysAccountService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新账户信息
     *
     * @param updateDto 账户更新参数
     * @return 更新后的账户
     */
    @PutMapping
    @Operation(summary = "更新账户信息")
    public Result<SysAccount> update(@Valid @RequestBody @Parameter(description = "账户更新参数")SysAccountUpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysAccount existingSysAccount = sysAccountService.getById(updateDto.id());
        if (existingSysAccount == null) {
            return Result.error("账户不存在");
        }
        
        SysAccount sysAccount = updateDto.toEntity(existingSysAccount);
        
        // 使用BaseService的updateEntity方法
        SysAccount result = sysAccountService.updateEntity(sysAccount);
        return Result.success(result);
    }

    /**
     * 分页查询账户列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询账户列表")
    public Result<Page<SysAccount>> page(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        Page<SysAccount> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysAccount> result = sysAccountService.pageWithQuery(page, queryDto);
        return Result.success(result);
    }

    /**
     * 根据ID获取账户详情
     *
     * @param id 账户ID
     * @return 账户详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取账户详情")
    public Result<SysAccount> getInfo(@PathVariable @Parameter(description = "账户ID") Long id) {
        SysAccount sysAccount = sysAccountService.getEntityById(id);
        return Result.success(sysAccount);
    }

    /**
     * 获取账户列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 账户列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取账户列表")
    public Result<List<SysAccount>> list(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        List<SysAccount> list = sysAccountService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出账户数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出账户数据")
    @SaCheckPermission("user:export")
    public Result<List<SysAccount>> export(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        List<SysAccount> data = sysAccountService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计账户数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计账户数量")
    @SaCheckPermission("user:count")
    public Result<Long> count(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        long count = sysAccountService.countWithQuery(queryDto);
        return Result.success(count);
    }

    /**
     * 检查登录名是否可用
     *
     * @param loginName 登录名
     * @return 是否可用
     */
    @GetMapping("/check-login-name")
    @Operation(summary = "检查登录名是否可用")
    public Result<Boolean> checkLoginName(@RequestParam @Parameter(description = "登录名") String loginName) {
        boolean available = !sysAccountBizService.existsByLoginName(loginName);
        return Result.success(available);
    }

    /**
     * 检查邮箱是否可用
     *
     * @param email 邮箱地址
     * @return 是否可用
     */
    @GetMapping("/check-email")
    @Operation(summary = "检查邮箱是否可用")
    public Result<Boolean> checkEmail(@RequestParam @Parameter(description = "邮箱地址") String email) {
        boolean available = !sysAccountBizService.existsByEmail(email);
        return Result.success(available);
    }


}
