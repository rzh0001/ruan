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
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysAccount account = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        SysAccount result = sysAccountService.createEntity(account);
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
        // 使用BaseService的removeById方法
        boolean success = sysAccountService.removeById(id);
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
        // 使用BaseService的batchDelete方法
        boolean success = sysAccountService.batchDelete(ids);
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
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysAccount existingAccount = sysAccountService.getById(updateDto.id());
        if (existingAccount == null) {
            return Result.error("账户不存在");
        }
        
        SysAccount account = updateDto.toEntity(existingAccount);
        
        // 使用BaseService的updateEntity方法
        SysAccount result = sysAccountService.updateEntity(account);
        return Result.success(result);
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
        // 使用BaseService的getById方法
        SysAccount account = sysAccountService.getById(id);
        if (account == null) {
            return Result.error("账户不存在");
        }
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
        // 使用BaseService的pageWithQuery方法
        Page<SysAccount> page = new Page<>(queryDto.getEffectivePageNum(), queryDto.getEffectivePageSize());
        Page<SysAccount> pageResult = sysAccountService.pageWithQuery(page, queryDto);
        return Result.success(pageResult);
    }

}
