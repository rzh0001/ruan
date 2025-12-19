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
 * 用户表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "用户表管理接口")
@RequestMapping("/api/sysAccount")
@RequiredArgsConstructor
public class SysAccountController {

    private final SysAccountService sysAccountService;

    /**
     * 创建用户表
     *
     * @param createDto 用户表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建用户表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "用户表创建参数") SysAccountCreateDto createDto) {
        SysAccount sysAccount = new SysAccount();
        BeanUtils.copyProperties(createDto, sysAccount);
        boolean success = sysAccountService.save(sysAccount);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除用户表
     *
     * @param id 用户表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除用户表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "用户表ID") Long id) {
        boolean success = sysAccountService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除用户表
     *
     * @param ids 用户表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除用户表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "用户表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysAccountService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新用户表信息
     *
     * @param updateDto 用户表更新参数（必须包含version字段用于乐观锁）
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新用户表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "用户表更新参数") SysAccountUpdateDto updateDto) {
        SysAccount sysAccount = new SysAccount();
        BeanUtils.copyProperties(updateDto, sysAccount);
        
        boolean success = sysAccountService.updateById(sysAccount);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取用户表列表
     *
     * @param queryDto 查询参数
     * @return 用户表列表
     */
    @GetMapping
    @Operation(summary = "获取用户表列表")
    public Result<List<SysAccount>> list(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        List<SysAccount> list = sysAccountService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取用户表详情
     *
     * @param id 用户表ID
     * @return 用户表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取用户表详情")
    public Result<SysAccount> getInfo(@PathVariable @Parameter(description = "用户表ID") Long id) {
        SysAccount entity = sysAccountService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询用户表列表
     *
     * @param queryDto 查询参数（包含分页信息）
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询用户表列表")
    public Result<Page<SysAccount>> page(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        // 构建分页对象
        int pageNum = queryDto.pageNum() != null ? queryDto.pageNum() : 1;
        int pageSize = queryDto.pageSize() != null ? queryDto.pageSize() : 10;
        Page<SysAccount> page = new Page<>(pageNum, pageSize);
        
        Page<SysAccount> pageResult = sysAccountService.pageWithConditions(
            page, 
            queryDto.loginName(), 
            queryDto.nickname(), 
            queryDto.email(), 
            queryDto.status(), 
            queryDto.deptId()
        );
        return Result.success(pageResult);
    }

}
