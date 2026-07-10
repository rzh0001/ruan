package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysDict;
import com.ruanzh.sys.service.SysDictService;
import com.ruanzh.web.domain.Result;

import com.ruanzh.base.BaseController;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysDictCreateDto;
import com.ruanzh.sys.entity.dto.SysDictUpdateDto;
import com.ruanzh.sys.entity.dto.SysDictQueryDto;
import jakarta.validation.Valid;

/**
 * 字典表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "字典表管理接口")
@RequestMapping("/api/system/sysDict")
@RequiredArgsConstructor
public class SysDictController extends BaseController {

    private final SysDictService sysDictService;

    /**
     * 创建字典表
     *
     * @param createDto 字典表创建参数
     * @return 创建的字典表
     */
    @PostMapping
    @Operation(summary = "创建字典表")
    public Result<SysDict> create(@Valid @RequestBody @Parameter(description = "字典表创建参数")SysDictCreateDto createDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysDict sysDict = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        SysDict result = sysDictService.createEntity(sysDict);
        return Result.success(result);
    }

    /**
     * 删除字典表
     *
     * @param id 字典表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除字典表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "字典表ID") Long id) {
        boolean success = sysDictService.deleteEntity(id);
        return Result.success(success);
    }

    /**
     * 批量删除字典表
     *
     * @param ids 字典表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除字典表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "字典表ID列表") List<Long> ids) {
        boolean success = sysDictService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新字典表信息
     *
     * @param updateDto 字典表更新参数
     * @return 更新后的字典表
     */
    @PutMapping
    @Operation(summary = "更新字典表信息")
    public Result<SysDict> update(@Valid @RequestBody @Parameter(description = "字典表更新参数")SysDictUpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysDict existingSysDict = sysDictService.getById(updateDto.id());
        if (existingSysDict == null) {
            return Result.error("字典表不存在");
        }
        
        SysDict sysDict = updateDto.toEntity(existingSysDict);
        
        // 使用BaseService的updateEntity方法
        SysDict result = sysDictService.updateEntity(sysDict);
        return Result.success(result);
    }

    /**
     * 分页查询字典表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询字典表列表")
    public Result<Page<SysDict>> page(@Parameter(description = "查询参数") SysDictQueryDto queryDto) {
        Page<SysDict> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysDict> result = sysDictService.pageWithQuery(page, queryDto);
        return Result.success(result);
    }

    /**
     * 根据ID获取字典表详情
     *
     * @param id 字典表ID
     * @return 字典表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取字典表详情")
    public Result<SysDict> getInfo(@PathVariable @Parameter(description = "字典表ID") Long id) {
        SysDict sysDict = sysDictService.getEntityById(id);
        return Result.success(sysDict);
    }

    /**
     * 获取字典表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 字典表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取字典表列表")
    public Result<List<SysDict>> list(@Parameter(description = "查询参数") SysDictQueryDto queryDto) {
        List<SysDict> list = sysDictService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出字典表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出字典表数据")
    @SaCheckPermission("dict:export")
    public Result<List<SysDict>> export(@Parameter(description = "查询参数") SysDictQueryDto queryDto) {
        List<SysDict> data = sysDictService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计字典表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计字典表数量")
    @SaCheckPermission("dict:count")
    public Result<Long> count(@Parameter(description = "查询参数") SysDictQueryDto queryDto) {
        long count = sysDictService.countWithQuery(queryDto);
        return Result.success(count);
    }


}