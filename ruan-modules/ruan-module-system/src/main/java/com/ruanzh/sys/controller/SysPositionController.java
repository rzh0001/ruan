package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.service.SysPositionService;
import com.ruanzh.web.domain.Result;

import com.ruanzh.base.BaseController;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysPositionCreateDto;
import com.ruanzh.sys.entity.dto.SysPositionUpdateDto;
import com.ruanzh.sys.entity.dto.SysPositionQueryDto;
import jakarta.validation.Valid;

/**
 * 职位表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "职位表管理接口")
@RequestMapping("/api/system/sysPosition")
@RequiredArgsConstructor
public class SysPositionController extends BaseController {

    private final SysPositionService sysPositionService;

    /**
     * 创建职位表
     *
     * @param createDto 职位表创建参数
     * @return 创建的职位表
     */
    @PostMapping
    @Operation(summary = "创建职位表")
    public Result<SysPosition> create(@Valid @RequestBody @Parameter(description = "职位表创建参数")SysPositionCreateDto createDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysPosition sysPosition = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        SysPosition result = sysPositionService.createEntity(sysPosition);
        return Result.success(result);
    }

    /**
     * 删除职位表
     *
     * @param id 职位表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除职位表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "职位表ID") Long id) {
        boolean success = sysPositionService.deleteEntity(id);
        return Result.success(success);
    }

    /**
     * 批量删除职位表
     *
     * @param ids 职位表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除职位表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "职位表ID列表") List<Long> ids) {
        boolean success = sysPositionService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新职位表信息
     *
     * @param updateDto 职位表更新参数
     * @return 更新后的职位表
     */
    @PutMapping
    @Operation(summary = "更新职位表信息")
    public Result<SysPosition> update(@Valid @RequestBody @Parameter(description = "职位表更新参数")SysPositionUpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysPosition existingSysPosition = sysPositionService.getById(updateDto.id());
        if (existingSysPosition == null) {
            return Result.error("职位表不存在");
        }
        
        SysPosition sysPosition = updateDto.toEntity(existingSysPosition);
        
        // 使用BaseService的updateEntity方法
        SysPosition result = sysPositionService.updateEntity(sysPosition);
        return Result.success(result);
    }

    /**
     * 分页查询职位表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询职位表列表")
    public Result<Page<SysPosition>> page(@Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        Page<SysPosition> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysPosition> result = sysPositionService.pageWithQuery(page, queryDto);
        return Result.success(result);
    }

    /**
     * 根据ID获取职位表详情
     *
     * @param id 职位表ID
     * @return 职位表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取职位表详情")
    public Result<SysPosition> getInfo(@PathVariable @Parameter(description = "职位表ID") Long id) {
        SysPosition sysPosition = sysPositionService.getEntityById(id);
        return Result.success(sysPosition);
    }

    /**
     * 获取职位表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 职位表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取职位表列表")
    public Result<List<SysPosition>> list(@Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        List<SysPosition> list = sysPositionService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出职位表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出职位表数据")
    @SaCheckPermission("position:export")
    public Result<List<SysPosition>> export(@Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        List<SysPosition> data = sysPositionService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计职位表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计职位表数量")
    @SaCheckPermission("position:count")
    public Result<Long> count(@Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        long count = sysPositionService.countWithQuery(queryDto);
        return Result.success(count);
    }


}