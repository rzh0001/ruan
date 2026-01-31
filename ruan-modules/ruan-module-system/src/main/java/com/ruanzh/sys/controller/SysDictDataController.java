package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.service.SysDictDataService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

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
@RequestMapping("/api/sysDictData")
@RequiredArgsConstructor
public class SysDictDataController {

    private final SysDictDataService sysDictDataService;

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
    public Result<Long> count(@Parameter(description = "查询参数") SysDictDataQueryDto queryDto) {
        long count = sysDictDataService.countWithQuery(queryDto);
        return Result.success(count);
    }

    /**
     * 获取字典数据表树形结构
     *
     * @return 字典数据表树形结构
     */
    @GetMapping("/tree")
    @Operation(summary = "获取字典数据表树形结构")
    public Result<List<SysDictDataTreeVO>> getTree() {
        List<SysDictDataTreeVO> tree = sysDictDataService.getTree();
        return Result.success(tree);
    }

    /**
     * 根据字典类型获取字典数据树形结构
     *
     * @param dictCode 字典标识
     * @return 字典数据树形结构
     */
    @GetMapping("/tree/{dictCode}")
    @Operation(summary = "根据字典类型获取字典数据树形结构")
    public Result<List<SysDictDataTreeVO>> getTreeByDictCode(@PathVariable @Parameter(description = "字典标识") String dictCode) {
        List<SysDictDataTreeVO> tree = sysDictDataService.getTreeByDictCode(dictCode);
        return Result.success(tree);
    }

    /**
     * 根据字典类型获取字典数据列表
     *
     * @param dictCode 字典标识
     * @return 字典数据列表
     */
    @GetMapping("/listByType/{dictCode}")
    @Operation(summary = "根据字典类型获取字典数据列表")
    public Result<List<SysDictData>> getListByDictCode(@PathVariable @Parameter(description = "字典标识") String dictCode) {
        List<SysDictData> list = sysDictDataService.getListByDictCode(dictCode);
        return Result.success(list);
    }

    /**
     * 获取所有字典数据（按字典编码归类）
     *
     * @return 按字典编码归类的字典数据（精简版）
     */
    @GetMapping("/getAllGrouped")
    @Operation(summary = "获取所有字典数据（按字典编码归类）")
    public Result<java.util.Map<String, List<SysDictDataSimpleVO>>> getAllGrouped() {
        java.util.Map<String, List<SysDictDataSimpleVO>> groupedData = sysDictDataService.getAllGroupedSimple();
        return Result.success(groupedData);
    }

}
