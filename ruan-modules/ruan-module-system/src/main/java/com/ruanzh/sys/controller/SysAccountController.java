package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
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

    /**
     * 创建账户
     *
     * @param createDto 账户创建参数
     * @return 创建的账户信息
     */
    @PostMapping
    @Operation(summary = "创建账户")
    public Result<SysAccount> add(@Valid @RequestBody @Parameter(description = "账户创建参数") SysAccountCreateDto createDto) {
        SysAccount account = sysAccountService.createAccount(createDto);
        return Result.success(account);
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
        boolean success = sysAccountService.deleteAccount(id);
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
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysAccountService.batchDeleteAccount(ids);
        return Result.success(success);
    }

    /**
     * 更新账户信息
     *
     * @param updateDto 账户更新参数
     * @return 更新后的账户信息
     */
    @PutMapping
    @Operation(summary = "更新账户信息")
    public Result<SysAccount> update(@Valid @RequestBody @Parameter(description = "账户更新参数") SysAccountUpdateDto updateDto) {
        SysAccount account = sysAccountService.updateAccount(updateDto);
        return Result.success(account);
    }

    /**
     * 获取账户列表
     *
     * @param queryDto 查询参数
     * @return 账户列表
     */
    @GetMapping
    @Operation(summary = "获取账户列表")
    public Result<List<SysAccount>> list(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        List<SysAccount> list = sysAccountService.getAccountsWithDataScope();
        return Result.success(list);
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
        SysAccount account = sysAccountService.getAccountById(id);
        return Result.success(account);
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
        Page<SysAccount> pageResult = sysAccountService.getAccountList(queryDto);
        return Result.success(pageResult);
    }

}
