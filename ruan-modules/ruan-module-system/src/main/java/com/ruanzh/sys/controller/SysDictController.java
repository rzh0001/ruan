package com.ruanzh.sys.controller;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysDict;
import com.ruanzh.sys.entity.vo.SysDictVO;
import com.ruanzh.sys.service.SysDictService;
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
@RequestMapping("/api/system/sys-dict")
@RequiredArgsConstructor
public class SysDictController extends BaseController {

    private final SysDictService sysDictService;
    private final SysVoConverter sysVoConverter;

    /**
     * 创建字典表
     *
     * @param createDto 字典表创建参数
     * @return 创建的字典表
     */
    @PostMapping
    @Operation(summary = "创建字典表")
    @SaCheckPermission("system:dict:create")
    public SysDictVO create(@Valid @RequestBody @Parameter(description = "字典表创建参数")SysDictCreateDto createDto) {
        SysDict sysDict = createDto.toEntity();
        return sysVoConverter.toDictVO(sysDictService.createEntity(sysDict));
    }

    /**
     * 删除字典表
     *
     * @param id 字典表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除字典表")
    @SaCheckPermission("system:dict:delete")
    public boolean remove(@PathVariable @Parameter(description = "字典表ID") UUID id) {
        return sysDictService.deleteEntity(id);
    }

    /**
     * 批量删除字典表
     *
     * @param ids 字典表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除字典表")
    @SaCheckPermission("system:dict:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "字典表ID列表") List<UUID> ids) {
        return sysDictService.batchDeleteEntity(ids);
    }

    /**
     * 更新字典表信息
     *
     * @param updateDto 字典表更新参数
     * @return 更新后的字典表
     */
    @PutMapping
    @Operation(summary = "更新字典表信息")
    @SaCheckPermission("system:dict:update")
    public SysDictVO update(@Valid @RequestBody @Parameter(description = "字典表更新参数")SysDictUpdateDto updateDto) {
        SysDict existingSysDict = sysDictService.getById(updateDto.id());
        if (existingSysDict == null) {
            throw new BusinessException("字典表不存在");
        }
        SysDict sysDict = updateDto.toEntity(existingSysDict);
        return sysVoConverter.toDictVO(sysDictService.updateEntity(sysDict));
    }

    /**
     * 分页查询字典表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询字典表列表")
    @SaCheckPermission("system:dict:view")
    public Page<SysDictVO> page(@Parameter(description = "查询参数") SysDictQueryDto queryDto) {
        Page<SysDict> page = PageUtils.of(queryDto.pageNum(), queryDto.pageSize());
        Page<SysDict> result = sysDictService.pageWithQuery(page, queryDto);
        return sysVoConverter.toPage(result, sysVoConverter::toDictVO);
    }

    /**
     * 根据ID获取字典表详情
     *
     * @param id 字典表ID
     * @return 字典表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取字典表详情")
    @SaCheckPermission("system:dict:view")
    public SysDictVO getInfo(@PathVariable @Parameter(description = "字典表ID") UUID id) {
        return sysVoConverter.toDictVO(sysDictService.getEntityById(id));
    }

    /**
     * 获取字典表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 字典表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取字典表列表")
    @SaCheckPermission("system:dict:view")
    public List<SysDictVO> list(@Parameter(description = "查询参数") SysDictQueryDto queryDto) {
        List<SysDict> list = sysDictService.listWithQuery(queryDto);
        return sysVoConverter.toList(list, sysVoConverter::toDictVO);
    }

    /**
     * 导出字典表数据（Excel）
     *
     * @param queryDto 查询参数
     */
    @GetMapping("/export")
    @Operation(summary = "导出字典表数据")
    @SaCheckPermission("system:dict:export")
    public void export(@Parameter(description = "查询参数") SysDictQueryDto queryDto,
                       HttpServletResponse response) {
        List<SysDict> list = sysDictService.exportData(queryDto);
        ExcelExportUtil.export(list, Map.of(
            "id", "字典ID",
            "dictName", "字典名称",
            "dictCode", "字典标识",
            "description", "字典描述"
        ), "字典数据", response);
    }

    /**
     * 统计字典表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计字典表数量")
    @SaCheckPermission("system:dict:count")
    public long count(@Parameter(description = "查询参数") SysDictQueryDto queryDto) {
        return sysDictService.countWithQuery(queryDto);
    }


}
