package com.ruanzh.sys.controller;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.sys.entity.vo.SysConfigVO;
import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.sys.service.biz.SysVoConverter;
import com.ruanzh.web.exception.BusinessException;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.util.Map;

import com.ruanzh.base.util.ExcelExportUtil;
import jakarta.servlet.http.HttpServletResponse;
import com.ruanzh.sys.entity.dto.SysConfigCreateDto;
import com.ruanzh.sys.entity.dto.SysConfigUpdateDto;
import com.ruanzh.sys.entity.dto.SysConfigQueryDto;
import jakarta.validation.Valid;

/**
 * 系统配置表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "系统配置表管理接口")
@RequestMapping("/api/system/sys-config")
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigService sysConfigService;
    private final SysVoConverter sysVoConverter;

    /**
     * 创建系统配置表
     *
     * @param createDto 系统配置表创建参数
     * @return 创建的系统配置表
     */
    @PostMapping
    @Operation(summary = "创建系统配置表")
    @SaCheckPermission("system:config:create")
    public SysConfigVO create(@Valid @RequestBody @Parameter(description = "系统配置表创建参数")SysConfigCreateDto createDto) {
        SysConfig sysConfig = createDto.toEntity();
        return sysVoConverter.toConfigVO(sysConfigService.createEntity(sysConfig));
    }

    /**
     * 删除系统配置表
     *
     * @param id 系统配置表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除系统配置表")
    @SaCheckPermission("system:config:delete")
    public boolean remove(@PathVariable @Parameter(description = "系统配置表ID") UUID id) {
        return sysConfigService.deleteEntity(id);
    }

    /**
     * 批量删除系统配置表
     *
     * @param ids 系统配置表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除系统配置表")
    @SaCheckPermission("system:config:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "系统配置表ID列表") List<UUID> ids) {
        return sysConfigService.batchDeleteEntity(ids);
    }

    /**
     * 更新系统配置表信息
     *
     * @param updateDto 系统配置表更新参数
     * @return 更新后的系统配置表
     */
    @PutMapping
    @Operation(summary = "更新系统配置表信息")
    @SaCheckPermission("system:config:update")
    public SysConfigVO update(@Valid @RequestBody @Parameter(description = "系统配置表更新参数")SysConfigUpdateDto updateDto) {
        SysConfig existingSysConfig = sysConfigService.getById(updateDto.id());
        if (existingSysConfig == null) {
            throw new BusinessException("系统配置表不存在");
        }
        SysConfig sysConfig = updateDto.toEntity(existingSysConfig);
        return sysVoConverter.toConfigVO(sysConfigService.updateEntity(sysConfig));
    }

    /**
     * 分页查询系统配置表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询系统配置表列表")
    @SaCheckPermission("system:config:view")
    public Page<SysConfigVO> page(@Parameter(description = "查询参数") SysConfigQueryDto queryDto) {
        Page<SysConfig> page = PageUtils.of(queryDto.pageNum(), queryDto.pageSize());
        Page<SysConfig> result = sysConfigService.pageWithQuery(page, queryDto);
        return sysVoConverter.toPage(result, sysVoConverter::toConfigVO);
    }

    /**
     * 根据ID获取系统配置表详情
     *
     * @param id 系统配置表ID
     * @return 系统配置表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取系统配置表详情")
    @SaCheckPermission("system:config:view")
    public SysConfigVO getInfo(@PathVariable @Parameter(description = "系统配置表ID") UUID id) {
        return sysVoConverter.toConfigVO(sysConfigService.getEntityById(id));
    }

    /**
     * 获取系统配置表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 系统配置表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取系统配置表列表")
    @SaCheckPermission("system:config:view")
    public List<SysConfigVO> list(@Parameter(description = "查询参数") SysConfigQueryDto queryDto) {
        List<SysConfig> list = sysConfigService.listWithQuery(queryDto);
        return sysVoConverter.toList(list, sysVoConverter::toConfigVO);
    }

    /**
     * 导出系统配置表数据（Excel）
     *
     * @param queryDto 查询参数
     */
    @GetMapping("/export")
    @Operation(summary = "导出系统配置表数据")
    @SaCheckPermission("system:config:export")
    public void export(@Parameter(description = "查询参数") SysConfigQueryDto queryDto,
                       HttpServletResponse response) {
        List<SysConfig> list = sysConfigService.exportData(queryDto);
        ExcelExportUtil.export(list, Map.of(
            "id", "配置ID",
            "configName", "参数名称",
            "configKey", "参数键名",
            "configValue", "参数键值",
            "remark", "备注"
        ), "系统配置", response);
    }

    /**
     * 统计系统配置表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计系统配置表数量")
    @SaCheckPermission("system:config:count")
    public long count(@Parameter(description = "查询参数") SysConfigQueryDto queryDto) {
        return sysConfigService.countWithQuery(queryDto);
    }


}
