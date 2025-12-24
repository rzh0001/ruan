package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysDeptCreateDto;
import com.ruanzh.sys.entity.dto.SysDeptUpdateDto;
import com.ruanzh.sys.entity.dto.SysDeptQueryDto;
import jakarta.validation.Valid;

/**
 * 部门表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "部门表管理接口")
@RequestMapping("/api/sysDept")
@RequiredArgsConstructor
public class SysDeptController {

    private final SysDeptService sysDeptService;

    /**
     * 创建部门表
     *
     * @param createDto 部门表创建参数
     * @return 创建的部门表
     */
    @PostMapping
    @Operation(summary = "创建部门表")
    public Result<SysDept> create(@Valid @RequestBody @Parameter(description = "部门表创建参数")SysDeptCreateDto createDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysDept sysDept = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        SysDept result = sysDeptService.createEntity(sysDept);
        return Result.success(result);
    }

    /**
     * 删除部门表
     *
     * @param id 部门表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除部门表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "部门表ID") Long id) {
        boolean success = sysDeptService.deleteEntity(id);
        return Result.success(success);
    }

    /**
     * 批量删除部门表
     *
     * @param ids 部门表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除部门表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "部门表ID列表") List<Long> ids) {
        boolean success = sysDeptService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新部门表信息
     *
     * @param updateDto 部门表更新参数
     * @return 更新后的部门表
     */
    @PutMapping
    @Operation(summary = "更新部门表信息")
    public Result<SysDept> update(@Valid @RequestBody @Parameter(description = "部门表更新参数")SysDeptUpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysDept existingSysDept = sysDeptService.getById(updateDto.id());
        if (existingSysDept == null) {
            return Result.error("部门表不存在");
        }
        
        SysDept sysDept = updateDto.toEntity(existingSysDept);
        
        // 使用BaseService的updateEntity方法
        SysDept result = sysDeptService.updateEntity(sysDept);
        return Result.success(result);
    }

    /**
     * 分页查询部门表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询部门表列表")
    public Result<Page<SysDept>> page(@Parameter(description = "查询参数") SysDeptQueryDto queryDto) {
        Page<SysDept> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysDept> result = sysDeptService.pageWithQuery(page, queryDto);
        return Result.success(result);
    }

    /**
     * 根据ID获取部门表详情
     *
     * @param id 部门表ID
     * @return 部门表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取部门表详情")
    public Result<SysDept> getInfo(@PathVariable @Parameter(description = "部门表ID") Long id) {
        SysDept sysDept = sysDeptService.getEntityById(id);
        return Result.success(sysDept);
    }

    /**
     * 获取部门表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 部门表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取部门表列表")
    public Result<List<SysDept>> list(@Parameter(description = "查询参数") SysDeptQueryDto queryDto) {
        List<SysDept> list = sysDeptService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出部门表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出部门表数据")
    public Result<List<SysDept>> export(@Parameter(description = "查询参数") SysDeptQueryDto queryDto) {
        List<SysDept> data = sysDeptService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计部门表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计部门表数量")
    public Result<Long> count(@Parameter(description = "查询参数") SysDeptQueryDto queryDto) {
        long count = sysDeptService.countWithQuery(queryDto);
        return Result.success(count);
    }

    /**
     * 获取部门树形结构
     *
     * @return 部门树
     */
    @GetMapping("/tree")
    @Operation(summary = "获取部门树形结构")
    public Result<List<SysDeptTreeVO>> tree() {
        List<SysDeptTreeVO> tree = sysDeptService.getDeptTree();
        return Result.success(tree);
    }

    /**
     * 获取指定部门的子部门ID列表
     *
     * @param deptId 部门ID
     * @return 子部门ID列表
     */
    @GetMapping("/{deptId}/children")
    @Operation(summary = "获取子部门ID列表")
    public Result<List<Long>> getChildDeptIds(@PathVariable @Parameter(description = "部门ID") Long deptId) {
        List<Long> childIds = sysDeptService.getChildDeptIds(deptId);
        return Result.success(childIds);
    }

}
