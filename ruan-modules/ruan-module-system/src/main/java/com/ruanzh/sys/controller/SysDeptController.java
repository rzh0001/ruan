package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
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
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建部门表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "部门表创建参数") SysDeptCreateDto createDto) {
        SysDept sysDept = new SysDept();
        BeanUtils.copyProperties(createDto, sysDept);
        boolean success = sysDeptService.save(sysDept);
        return success ? Result.success(true) : Result.error("创建失败");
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
        boolean success = sysDeptService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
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
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysDeptService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新部门表信息
     *
     * @param updateDto 部门表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新部门表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "部门表更新参数") SysDeptUpdateDto updateDto) {

        SysDept sysDept = new SysDept();
        BeanUtils.copyProperties(updateDto, sysDept);
        boolean success = sysDeptService.updateById(sysDept);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取部门表列表
     *
     * @param queryDto 查询参数
     * @return 部门表列表
     */
    @GetMapping
    @Operation(summary = "获取部门表列表")
    public Result<List<SysDept>> list(@Parameter(description = "查询参数") SysDeptQueryDto queryDto) {
        List<SysDept> list = sysDeptService.list();
        return Result.success(list);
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
        SysDept entity = sysDeptService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询部门表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询部门表列表")
    public Result<Page<SysDept>> page(@Parameter(description = "分页信息") Page<SysDept> page, @Parameter(description = "查询参数") SysDeptQueryDto queryDto) {
        Page<SysDept> pageResult = sysDeptService.page(page);
        return Result.success(pageResult);
    }

}
