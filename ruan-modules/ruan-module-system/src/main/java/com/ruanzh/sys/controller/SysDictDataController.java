package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.service.SysDictDataService;
import com.ruanzh.sys.service.biz.SysDictDataBizService;
import com.ruanzh.web.domain.Result;

import com.ruanzh.base.BaseController;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.util.Map;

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
@RequestMapping("/api/system/sysDictData")
@RequiredArgsConstructor
public class SysDictDataController extends BaseController {

    private final SysDictDataService sysDictDataService;
    private final SysDictDataBizService sysDictDataBizService;

    /**
     * 创建字典数据表
     *
     * @param createDto 字典数据表创建参数
     * @return 创建的字典数据表
     */
    @PostMapping
    @Operation(summary = "创建字典数据表")
    public Result<SysDictData> create(@Valid @RequestBody @Parameter(description = "字典数据表创建参数")SysDictDataCreateDto createDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysDictData sysDictData = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        SysDictData result = sysDictDataService.createEntity(sysDictData);
        return Result.success(result);
    }

    /**
     * 删除字典数据表
     *
     * @param id 字典数据表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除字典数据表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "字典数据表ID") Long id) {
        boolean success = sysDictDataService.deleteEntity(id);
        return Result.success(success);
    }

    /**
     * 批量删除字典数据表
     *
     * @param ids 字典数据表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除字典数据表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "字典数据表ID列表") List<Long> ids) {
        boolean success = sysDictDataService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新字典数据表信息
     *
     * @param updateDto 字典数据表更新参数
     * @return 更新后的字典数据表
     */
    @PutMapping
    @Operation(summary = "更新字典数据表信息")
    public Result<SysDictData> update(@Valid @RequestBody @Parameter(description = "字典数据表更新参数")SysDictDataUpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysDictData existingSysDictData = sysDictDataService.getById(updateDto.id());
        if (existingSysDictData == null) {
            return Result.error("字典数据表不存在");
        }
        
        SysDictData sysDictData = updateDto.toEntity(existingSysDictData);
        
        // 使用BaseService的updateEntity方法
        SysDictData result = sysDictDataService.updateEntity(sysDictData);
        return Result.success(result);
    }

    /**
     * 分页查询字典数据表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询字典数据表列表")
    public Result<Page<SysDictData>> page(@Parameter(description = "查询参数") SysDictDataQueryDto queryDto) {
        Page<SysDictData> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysDictData> result = sysDictDataService.pageWithQuery(page, queryDto);
        return Result.success(result);
    }

    /**
     * 根据ID获取字典数据表详情
     *
     * @param id 字典数据表ID
     * @return 字典数据表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取字典数据表详情")
    public Result<SysDictData> getInfo(@PathVariable @Parameter(description = "字典数据表ID") Long id) {
        SysDictData sysDictData = sysDictDataService.getEntityById(id);
        return Result.success(sysDictData);
    }

    /**
     * 获取字典数据表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 字典数据表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取字典数据表列表")
    public Result<List<SysDictData>> list(@Parameter(description = "查询参数") SysDictDataQueryDto queryDto) {
        List<SysDictData> list = sysDictDataService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出字典数据表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出字典数据表数据")
    @SaCheckPermission("dict_data:export")
    public Result<List<SysDictData>> export(@Parameter(description = "查询参数") SysDictDataQueryDto queryDto) {
        List<SysDictData> data = sysDictDataService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计字典数据表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计字典数据表数量")
    @SaCheckPermission("dict_data:count")
    public Result<Long> count(@Parameter(description = "查询参数") SysDictDataQueryDto queryDto) {
        long count = sysDictDataService.countWithQuery(queryDto);
        return Result.success(count);
    }

    /**
     * 获取字典数据表树形结构
     *
     * @return 树形结构列表
     */
    @GetMapping("/tree")
    @Operation(summary = "获取字典数据表树形结构")
    public Result<List<SysDictDataTreeVO>> getTree() {
        List<SysDictDataTreeVO> tree = sysDictDataService.getTree();
        return Result.success(tree);
    }

    /**
     * 根据字典类型获取树形结构数据
     *
     * @param dictCode 字典标识
     * @return 树形结构列表
     */
    @GetMapping("/tree/{dictCode}")
    @Operation(summary = "根据字典类型获取树形结构数据")
    public Result<List<SysDictDataTreeVO>> getTreeByDictCode(
            @PathVariable @Parameter(description = "字典标识") String dictCode) {
        List<SysDictDataTreeVO> tree = sysDictDataBizService.getTreeByDictCode(dictCode);
        return Result.success(tree);
    }

    /**
     * 根据字典类型获取字典数据列表
     *
     * @param dictCode 字典标识
     * @return 字典数据列表
     */
    @GetMapping("/list/{dictCode}")
    @Operation(summary = "根据字典类型获取字典数据列表")
    public Result<List<SysDictData>> getListByDictCode(
            @PathVariable @Parameter(description = "字典标识") String dictCode) {
        List<SysDictData> list = sysDictDataBizService.getListByDictCode(dictCode);
        return Result.success(list);
    }

    /**
     * 获取所有字典数据（按字典编码归类）
     *
     * @return 按字典编码归类的字典数据
     */
    @GetMapping("/all/grouped")
    @Operation(summary = "获取所有字典数据（按字典编码归类）")
    public Result<Map<String, List<SysDictData>>> getAllGroupedByDictCode() {
        Map<String, List<SysDictData>> result = sysDictDataBizService.getAllGroupedByDictCode();
        return Result.success(result);
    }

    /**
     * 获取所有字典数据（按字典编码归类，精简版）
     *
     * @return 按字典编码归类的字典数据（精简版）
     */
    @GetMapping("/all/grouped/simple")
    @Operation(summary = "获取所有字典数据（按字典编码归类，精简版）")
    public Result<Map<String, List<SysDictDataSimpleVO>>> getAllGroupedSimple() {
        Map<String, List<SysDictDataSimpleVO>> result = sysDictDataBizService.getAllGroupedSimple();
        return Result.success(result);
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
    public Result<String> getDictLabel(
            @PathVariable @Parameter(description = "字典编码") String dictCode,
            @PathVariable @Parameter(description = "字典值") String dictValue) {
        String label = sysDictDataBizService.getDictLabel(dictCode, dictValue);
        return Result.success(label);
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
    public Result<String> getDictValue(
            @PathVariable @Parameter(description = "字典编码") String dictCode,
            @PathVariable @Parameter(description = "字典标签") String dictLabel) {
        String value = sysDictDataBizService.getDictValue(dictCode, dictLabel);
        return Result.success(value);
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
    public Result<Boolean> existsDictValue(
            @PathVariable @Parameter(description = "字典编码") String dictCode,
            @PathVariable @Parameter(description = "字典值") String dictValue) {
        boolean exists = sysDictDataBizService.existsDictValue(dictCode, dictValue);
        return Result.success(exists);
    }

    /**
     * 刷新字典缓存
     *
     * @param dictCode 字典编码，为空时刷新所有
     * @return 操作结果
     */
    @PostMapping("/cache/refresh")
    @Operation(summary = "刷新字典缓存")
    public Result<Void> refreshCache(
            @RequestParam(required = false) @Parameter(description = "字典编码") String dictCode) {
        sysDictDataBizService.refreshCache(dictCode);
        return Result.success();
    }

}