package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.service.SysPositionService;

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
 * 职位表管理控制层。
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
     * 创建职位表。
     *
     * @param createDto 职位表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建职位表")
    public boolean add(@Valid @RequestBody @Parameter(description = "职位表创建参数") SysPositionCreateDto createDto) {
        SysPosition sysPosition = new SysPosition();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, sysPosition); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysPositionService.save(sysPosition);
    }

    /**
     * 删除职位表。
     *
     * @param id 职位表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除职位表")
    public boolean remove(@PathVariable @Parameter(description = "职位表ID") Long id) {
        return sysPositionService.removeById(id);
    }

    /**
     * 更新职位表信息。
     *
     * @param updateDto 职位表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新职位表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "职位表更新参数") SysPositionUpdateDto updateDto) {

        SysPosition sysPosition = new SysPosition();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, sysPosition); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysPositionService.updateById(sysPosition);
    }

    /**
     * 获取职位表列表。
     *
     * @param queryDto 查询参数
     * @return 职位表列表
     */
    @GetMapping
    @Operation(summary = "获取职位表列表")
    public List<SysPosition> list(@Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        return sysPositionService.list();
    }

    /**
     * 根据ID获取职位表详情。
     *
     * @param id 职位表ID
     * @return 职位表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取职位表详情")
    public SysPosition getInfo(@PathVariable @Parameter(description = "职位表ID") Long id) {
        return sysPositionService.getById(id);
    }

    /**
     * 分页查询职位表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询职位表列表")
    public Page<SysPosition> page(@Parameter(description = "分页信息") Page<SysPosition> page, @Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        return sysPositionService.page(page);
    }

}
