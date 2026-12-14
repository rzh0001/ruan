package com.ruanzh.sys.controller;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.vo.SysDictDataVO;
import com.ruanzh.sys.service.SysDictDataService;
import com.ruanzh.sys.service.biz.SysDictDataBizService;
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
import com.ruanzh.sys.entity.dto.SysDictDataCreateDto;
import com.ruanzh.sys.entity.dto.SysDictDataUpdateDto;
import com.ruanzh.sys.entity.dto.SysDictDataQueryDto;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import com.ruanzh.sys.entity.vo.SysDictDataSimpleVO;
import jakarta.validation.Valid;

/**
 * 字典数据表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "字典数据表管理接口")
@RequestMapping("/api/system/sys-dict-data")
@RequiredArgsConstructor
public class SysDictDataController extends BaseController {

    private final SysDictDataService sysDictDataService;
    private final SysDictDataBizService sysDictDataBizService;
    private final SysVoConverter sysVoConverter;

    /**
     * 创建字典数据表
     *
     * @param createDto 字典数据表创建参数
     * @return 创建的字典数据表
     */
    @PostMapping
    @Operation(summary = "创建字典数据表")
    @OperationLog(module = "字典数据", action = "创建", description = "新增字典数据项")
    @SaCheckPermission("system:dictData:create")
    public SysDictDataVO create(@Valid @RequestBody @Parameter(description = "字典数据表创建参数")SysDictDataCreateDto createDto) {
        SysDictData sysDictData = createDto.toEntity();
        return sysVoConverter.toDictDataVO(sysDictDataService.createEntity(sysDictData));
    }

    /**
     * 删除字典数据表
     *
     * @param id 字典数据表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除字典数据表")
    @OperationLog(module = "字典数据", action = "删除", description = "删除单个字典数据项")
    @SaCheckPermission("system:dictData:delete")
    public boolean remove(@PathVariable @Parameter(description = "字典数据表ID") UUID id) {
        return sysDictDataService.deleteEntity(id);
    }

    /**
     * 批量删除字典数据表
     *
     * @param ids 字典数据表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除字典数据表")
    @OperationLog(module = "字典数据", action = "批量删除", description = "批量删除字典数据项")
    @SaCheckPermission("system:dictData:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "字典数据表ID列表") List<UUID> ids) {
        return sysDictDataService.batchDeleteEntity(ids);
    }

    /**
     * 更新字典数据表信息
     *
     * @param updateDto 字典数据表更新参数
     * @return 更新后的字典数据表
     */
    @PutMapping
    @Operation(summary = "更新字典数据表信息")
    @OperationLog(module = "字典数据", action = "更新", description = "修改字典数据项")
    @SaCheckPermission("system:dictData:update")
    public SysDictDataVO update(@Valid @RequestBody @Parameter(description = "字典数据表更新参数")SysDictDataUpdateDto updateDto) {
        SysDictData existingSysDictData = sysDictDataService.getById(updateDto.id());
        if (existingSysDictData == null) {
            throw new BusinessException("字典数据表不存在");
        }
        SysDictData sysDictData = updateDto.toEntity(existingSysDictData);
        return sysVoConverter.toDictDataVO(sysDictDataService.updateEntity(sysDictData));
    }

    /**
     * 分页查询字典数据表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询字典数据表列表")
    @SaCheckPermission("system:dictData:view")
    public Page<SysDictDataVO> page(@Parameter(description = "查询参数") SysDictDataQueryDto queryDto) {
        Page<SysDictData> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysDictData> result = sysDictDataService.pageWithQuery(page, queryDto);
        return sysVoConverter.toPage(result, sysVoConverter::toDictDataVO);
    }

    /**
     * 根据ID获取字典数据表详情
     *
     * @param id 字典数据表ID
     * @return 字典数据表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取字典数据表详情")
    @SaCheckPermission("system:dictData:view")
    public SysDictDataVO getInfo(@PathVariable @Parameter(description = "字典数据表ID") UUID id) {
        return sysVoConverter.toDictDataVO(sysDictDataService.getEntityById(id));
    }

    /**
     * 获取字典数据表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 字典数据表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取字典数据表列表")
    @SaCheckPermission("system:dictData:view")
    public List<SysDictDataVO> list(@Parameter(description = "查询参数") SysDictDataQueryDto queryDto) {
        List<SysDictData> list = sysDictDataService.listWithQuery(queryDto);
        return sysVoConverter.toList(list, sysVoConverter::toDictDataVO);
    }

    /**
     * 导出字典数据表数据（Excel）
     *
     * @param queryDto 查询参数
     */
    @GetMapping("/export")
    @Operation(summary = "导出字典数据表数据")
    @SaCheckPermission("system:dictData:export")
    public void export(@Parameter(description = "查询参数") SysDictDataQueryDto queryDto,
                       HttpServletResponse response) {
        List<SysDictData> list = sysDictDataService.exportData(queryDto);
        ExcelExportUtil.export(list, Map.of(
            "id", "字典数据ID",
            "dictCode", "字典标识",
            "dictLabel", "字典标签",
            "dictValue", "字典键值",
            "parentId", "上级ID",
            "sortOrder", "显示顺序",
            "tagColor", "标签颜色",
            "remark", "备注"
        ), "字典数据明细", response);
    }

    /**
     * 统计字典数据表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计字典数据表数量")
    @SaCheckPermission("system:dictData:count")
    public long count(@Parameter(description = "查询参数") SysDictDataQueryDto queryDto) {
        return sysDictDataService.countWithQuery(queryDto);
    }

    /**
     * 获取字典数据表树形结构
     *
     * @return 树形结构列表
     */
    @GetMapping("/tree")
    @Operation(summary = "获取字典数据表树形结构")
    @SaCheckPermission("system:dictData:view")
    public List<SysDictDataTreeVO> getTree() {
        return sysDictDataService.getTree();
    }

    /**
     * 根据字典类型获取树形结构数据
     *
     * @param dictCode 字典标识
     * @return 树形结构列表
     */
    @GetMapping("/tree/{dictCode}")
    @Operation(summary = "根据字典类型获取树形结构数据")
    @SaCheckPermission("system:dictData:view")
    public List<SysDictDataTreeVO> getTreeByDictCode(
            @PathVariable @Parameter(description = "字典标识") String dictCode) {
        return sysDictDataBizService.getTreeByDictCode(dictCode);
    }

    /**
     * 根据字典类型获取字典数据列表
     *
     * @param dictCode 字典标识
     * @return 字典数据列表
     */
    @GetMapping("/list/{dictCode}")
    @Operation(summary = "根据字典类型获取字典数据列表")
    @SaCheckPermission("system:dictData:view")
    public List<SysDictDataVO> getListByDictCode(
            @PathVariable @Parameter(description = "字典标识") String dictCode) {
        List<SysDictData> list = sysDictDataBizService.getListByDictCode(dictCode);
        return sysVoConverter.toList(list, sysVoConverter::toDictDataVO);
    }

    /**
     * 获取所有字典数据（按字典编码归类）
     *
     * @return 按字典编码归类的字典数据
     */
    @GetMapping("/all/grouped")
    @Operation(summary = "获取所有字典数据（按字典编码归类）")
    @SaCheckPermission("system:dictData:view")
    public Map<String, List<SysDictDataVO>> getAllGroupedByDictCode() {
        Map<String, List<SysDictData>> grouped = sysDictDataBizService.getAllGroupedByDictCode();
        Map<String, List<SysDictDataVO>> result = new java.util.LinkedHashMap<>();
        grouped.forEach((key, value) -> result.put(key, sysVoConverter.toList(value, sysVoConverter::toDictDataVO)));
        return result;
    }

    /**
     * 获取所有字典数据（按字典编码归类，精简版）
     *
     * @return 按字典编码归类的字典数据（精简版）
     */
    @GetMapping("/all/grouped/simple")
    @Operation(summary = "获取所有字典数据（按字典编码归类，精简版）")
    @SaCheckPermission("system:dictData:view")
    public Map<String, List<SysDictDataSimpleVO>> getAllGroupedSimple() {
        return sysDictDataBizService.getAllGroupedSimple();
    }

    /**
     * 根据字典编码和字典值获取字典标签
     *
     * @param dictCode 字典编码
     * @param dictValue 字典值
     * @return 字典标签
     */
    @GetMapping("/label/{dictCode}/{dictValue}")
    @Operation(summary = "根据字典编码和字典值获取字典标签")
    @SaCheckPermission("system:dictData:view")
    public String getDictLabel(
            @PathVariable @Parameter(description = "字典编码") String dictCode,
            @PathVariable @Parameter(description = "字典值") String dictValue) {
        return sysDictDataBizService.getDictLabel(dictCode, dictValue);
    }

    /**
     * 根据字典编码和字典标签获取字典值
     *
     * @param dictCode 字典编码
     * @param dictLabel 字典标签
     * @return 字典值
     */
    @GetMapping("/value/{dictCode}/{dictLabel}")
    @Operation(summary = "根据字典编码和字典标签获取字典值")
    @SaCheckPermission("system:dictData:view")
    public String getDictValue(
            @PathVariable @Parameter(description = "字典编码") String dictCode,
            @PathVariable @Parameter(description = "字典标签") String dictLabel) {
        return sysDictDataBizService.getDictValue(dictCode, dictLabel);
    }

    /**
     * 检查字典值是否存在
     *
     * @param dictCode 字典编码
     * @param dictValue 字典值
     * @return 是否存在
     */
    @GetMapping("/exists/{dictCode}/{dictValue}")
    @Operation(summary = "检查字典值是否存在")
    @SaCheckPermission("system:dictData:view")
    public boolean existsDictValue(
            @PathVariable @Parameter(description = "字典编码") String dictCode,
            @PathVariable @Parameter(description = "字典值") String dictValue) {
        return sysDictDataBizService.existsDictValue(dictCode, dictValue);
    }

}
