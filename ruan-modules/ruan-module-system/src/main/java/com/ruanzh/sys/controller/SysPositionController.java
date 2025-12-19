package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.service.SysPositionService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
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
@RequestMapping("/api/sysPosition")
@RequiredArgsConstructor
public class SysPositionController {

    private final SysPositionService sysPositionService;

    /**
     * 创建职位表
     *
     * @param createDto 职位表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建职位表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "职位表创建参数") SysPositionCreateDto createDto) {
        SysPosition sysPosition = new SysPosition();
        BeanUtils.copyProperties(createDto, sysPosition);
        boolean success = sysPositionService.save(sysPosition);
        return success ? Result.success(true) : Result.error("创建失败");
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
        boolean success = sysPositionService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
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
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysPositionService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新职位表信息
     *
     * @param updateDto 职位表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新职位表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "职位表更新参数") SysPositionUpdateDto updateDto) {

        SysPosition sysPosition = new SysPosition();
        BeanUtils.copyProperties(updateDto, sysPosition);
        boolean success = sysPositionService.updateById(sysPosition);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取职位表列表
     *
     * @param queryDto 查询参数
     * @return 职位表列表
     */
    @GetMapping
    @Operation(summary = "获取职位表列表")
    public Result<List<SysPosition>> list(@Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        List<SysPosition> list = sysPositionService.list();
        return Result.success(list);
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
        SysPosition entity = sysPositionService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询职位表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询职位表列表")
    public Result<Page<SysPosition>> page(@Parameter(description = "分页信息") Page<SysPosition> page, @Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        Page<SysPosition> pageResult = sysPositionService.page(page);
        return Result.success(pageResult);
    }

}
