package com.ruanzh.sys.controller;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.vo.SysDeptVO;
import com.ruanzh.sys.service.SysDeptService;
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
import com.ruanzh.sys.entity.dto.SysDeptCreateDto;
import com.ruanzh.sys.entity.dto.SysDeptUpdateDto;
import com.ruanzh.sys.entity.dto.SysDeptQueryDto;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
import jakarta.validation.Valid;

/**
 * 部门表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "部门表管理接口")
@RequestMapping("/api/system/sys-dept")
@RequiredArgsConstructor
public class SysDeptController extends BaseController {

    private final SysDeptService sysDeptService;
    private final SysVoConverter sysVoConverter;

    /**
     * 创建部门表
     *
     * @param createDto 部门表创建参数
     * @return 创建的部门表
     */
    @PostMapping
    @Operation(summary = "创建部门表")
    @SaCheckPermission("system:dept:create")
    public SysDeptVO create(@Valid @RequestBody @Parameter(description = "部门表创建参数")SysDeptCreateDto createDto) {
        SysDept sysDept = createDto.toEntity();
        return sysVoConverter.toDeptVO(sysDeptService.createEntity(sysDept));
    }

    /**
     * 删除部门表
     *
     * @param id 部门表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除部门表")
    @SaCheckPermission("system:dept:delete")
    public boolean remove(@PathVariable @Parameter(description = "部门表ID") UUID id) {
        return sysDeptService.deleteEntity(id);
    }

    /**
     * 批量删除部门表
     *
     * @param ids 部门表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除部门表")
    @SaCheckPermission("system:dept:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "部门表ID列表") List<UUID> ids) {
        return sysDeptService.batchDeleteEntity(ids);
    }

    /**
     * 更新部门表信息
     *
     * @param updateDto 部门表更新参数
     * @return 更新后的部门表
     */
    @PutMapping
    @Operation(summary = "更新部门表信息")
    @SaCheckPermission("system:dept:update")
    public SysDeptVO update(@Valid @RequestBody @Parameter(description = "部门表更新参数")SysDeptUpdateDto updateDto) {
        SysDept existingSysDept = sysDeptService.getById(updateDto.id());
        if (existingSysDept == null) {
            throw new BusinessException("部门表不存在");
        }
        SysDept sysDept = updateDto.toEntity(existingSysDept);
        return sysVoConverter.toDeptVO(sysDeptService.updateEntity(sysDept));
    }

    /**
     * 分页查询部门表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询部门表列表")
    @SaCheckPermission("system:dept:view")
    public Page<SysDeptVO> page(@Parameter(description = "查询参数") SysDeptQueryDto queryDto) {
        Page<SysDept> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysDept> result = sysDeptService.pageWithQuery(page, queryDto);
        return sysVoConverter.toPage(result, sysVoConverter::toDeptVO);
    }

    /**
     * 根据ID获取部门表详情
     *
     * @param id 部门表ID
     * @return 部门表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取部门表详情")
    @SaCheckPermission("system:dept:view")
    public SysDeptVO getInfo(@PathVariable @Parameter(description = "部门表ID") UUID id) {
        return sysVoConverter.toDeptVO(sysDeptService.getEntityById(id));
    }

    /**
     * 获取部门表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 部门表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取部门表列表")
    @SaCheckPermission("system:dept:view")
    public List<SysDeptVO> list(@Parameter(description = "查询参数") SysDeptQueryDto queryDto) {
        List<SysDept> list = sysDeptService.listWithQuery(queryDto);
        return sysVoConverter.toList(list, sysVoConverter::toDeptVO);
    }

    /**
     * 导出部门表数据（Excel）
     *
     * @param queryDto 查询参数
     */
    @GetMapping("/export")
    @Operation(summary = "导出部门表数据")
    @SaCheckPermission("system:dept:export")
    public void export(@Parameter(description = "查询参数") SysDeptQueryDto queryDto,
                       HttpServletResponse response) {
        List<SysDept> list = sysDeptService.exportData(queryDto);
        ExcelExportUtil.export(list, Map.ofEntries(
            Map.entry("id", "部门ID"),
            Map.entry("deptName", "部门名称"),
            Map.entry("deptCode", "部门编码"),
            Map.entry("parentId", "父部门ID"),
            Map.entry("deptLevel", "部门层级"),
            Map.entry("deptPath", "部门路径"),
            Map.entry("leaderAccountId", "主管ID"),
            Map.entry("phone", "联系电话"),
            Map.entry("email", "邮箱"),
            Map.entry("status", "状态"),
            Map.entry("sortOrder", "显示顺序")
        ), "部门数据", response);
    }

    /**
     * 统计部门表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计部门表数量")
    @SaCheckPermission("system:dept:count")
    public long count(@Parameter(description = "查询参数") SysDeptQueryDto queryDto) {
        return sysDeptService.countWithQuery(queryDto);
    }

    /**
     * 获取部门表树形结构
     *
     * @return 树形结构列表
     */
    @GetMapping("/tree")
    @Operation(summary = "获取部门表树形结构")
    @SaCheckPermission("system:dept:view")
    public List<SysDeptTreeVO> getTree() {
        return sysDeptService.getTree();
    }

}
