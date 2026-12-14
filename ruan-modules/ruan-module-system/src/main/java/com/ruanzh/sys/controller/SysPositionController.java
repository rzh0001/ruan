package com.ruanzh.sys.controller;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.entity.vo.SysPositionVO;
import com.ruanzh.sys.service.SysPositionService;
import com.ruanzh.sys.service.biz.SysVoConverter;
import com.ruanzh.web.exception.BusinessException;

import com.ruanzh.base.BaseController;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.util.Map;

import com.ruanzh.base.util.ExcelExportUtil;
import jakarta.servlet.http.HttpServletResponse;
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
@RequestMapping("/api/system/sys-position")
@RequiredArgsConstructor
public class SysPositionController extends BaseController {

    private final SysPositionService sysPositionService;
    private final SysVoConverter sysVoConverter;

    /**
     * 创建职位表
     *
     * @param createDto 职位表创建参数
     * @return 创建的职位表
     */
    @PostMapping
    @Operation(summary = "创建职位表")
    @SaCheckPermission("system:position:create")
    public SysPositionVO create(@Valid @RequestBody @Parameter(description = "职位表创建参数")SysPositionCreateDto createDto) {
        SysPosition sysPosition = createDto.toEntity();
        return sysVoConverter.toPositionVO(sysPositionService.createEntity(sysPosition));
    }

    /**
     * 删除职位表
     *
     * @param id 职位表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除职位表")
    @SaCheckPermission("system:position:delete")
    public boolean remove(@PathVariable @Parameter(description = "职位表ID") UUID id) {
        return sysPositionService.deleteEntity(id);
    }

    /**
     * 批量删除职位表
     *
     * @param ids 职位表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除职位表")
    @SaCheckPermission("system:position:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "职位表ID列表") List<UUID> ids) {
        return sysPositionService.batchDeleteEntity(ids);
    }

    /**
     * 更新职位表信息
     *
     * @param updateDto 职位表更新参数
     * @return 更新后的职位表
     */
    @PutMapping
    @Operation(summary = "更新职位表信息")
    @SaCheckPermission("system:position:update")
    public SysPositionVO update(@Valid @RequestBody @Parameter(description = "职位表更新参数")SysPositionUpdateDto updateDto) {
        SysPosition existingSysPosition = sysPositionService.getById(updateDto.id());
        if (existingSysPosition == null) {
            throw new BusinessException("职位表不存在");
        }
        SysPosition sysPosition = updateDto.toEntity(existingSysPosition);
        return sysVoConverter.toPositionVO(sysPositionService.updateEntity(sysPosition));
    }

    /**
     * 分页查询职位表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询职位表列表")
    @SaCheckPermission("system:position:view")
    public Page<SysPositionVO> page(@Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        Page<SysPosition> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysPosition> result = sysPositionService.pageWithQuery(page, queryDto);
        return sysVoConverter.toPage(result, sysVoConverter::toPositionVO);
    }

    /**
     * 根据ID获取职位表详情
     *
     * @param id 职位表ID
     * @return 职位表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取职位表详情")
    @SaCheckPermission("system:position:view")
    public SysPositionVO getInfo(@PathVariable @Parameter(description = "职位表ID") UUID id) {
        return sysVoConverter.toPositionVO(sysPositionService.getEntityById(id));
    }

    /**
     * 获取职位表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 职位表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取职位表列表")
    @SaCheckPermission("system:position:view")
    public List<SysPositionVO> list(@Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        List<SysPosition> list = sysPositionService.listWithQuery(queryDto);
        return sysVoConverter.toList(list, sysVoConverter::toPositionVO);
    }

    /**
     * 导出职位表数据（Excel）
     *
     * @param queryDto 查询参数
     */
    @GetMapping("/export")
    @Operation(summary = "导出职位表数据")
    @SaCheckPermission("system:position:export")
    public void export(@Parameter(description = "查询参数") SysPositionQueryDto queryDto,
                       HttpServletResponse response) {
        List<SysPosition> list = sysPositionService.exportData(queryDto);
        ExcelExportUtil.export(list, Map.of(
            "id", "职位ID",
            "positionName", "职位名称",
            "positionCode", "职位编码",
            "positionLevel", "职位级别",
            "description", "职位描述",
            "status", "状态"
        ), "职位数据", response);
    }

    /**
     * 统计职位表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计职位表数量")
    @SaCheckPermission("system:position:count")
    public long count(@Parameter(description = "查询参数") SysPositionQueryDto queryDto) {
        return sysPositionService.countWithQuery(queryDto);
    }


}
