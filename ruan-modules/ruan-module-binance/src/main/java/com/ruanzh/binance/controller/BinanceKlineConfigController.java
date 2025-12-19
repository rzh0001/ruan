package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceKlineConfig;
import com.ruanzh.binance.service.BinanceKlineConfigService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceKlineConfigCreateDto;
import com.ruanzh.binance.entity.dto.BinanceKlineConfigUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceKlineConfigQueryDto;
import jakarta.validation.Valid;

/**
 * Binance K线同步配置表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "Binance K线同步配置表管理接口")
@RequestMapping("/api/binanceKlineConfig")
@RequiredArgsConstructor
public class BinanceKlineConfigController {

    private final BinanceKlineConfigService binanceKlineConfigService;

    /**
     * 创建Binance K线同步配置表
     *
     * @param createDto Binance K线同步配置表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建Binance K线同步配置表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "Binance K线同步配置表创建参数") BinanceKlineConfigCreateDto createDto) {
        BinanceKlineConfig binanceKlineConfig = new BinanceKlineConfig();
        BeanUtils.copyProperties(createDto, binanceKlineConfig);
        boolean success = binanceKlineConfigService.save(binanceKlineConfig);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除Binance K线同步配置表
     *
     * @param id Binance K线同步配置表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除Binance K线同步配置表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "Binance K线同步配置表ID") Long id) {
        boolean success = binanceKlineConfigService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除Binance K线同步配置表
     *
     * @param ids Binance K线同步配置表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除Binance K线同步配置表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "Binance K线同步配置表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceKlineConfigService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新Binance K线同步配置表信息
     *
     * @param updateDto Binance K线同步配置表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新Binance K线同步配置表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "Binance K线同步配置表更新参数") BinanceKlineConfigUpdateDto updateDto) {

        BinanceKlineConfig binanceKlineConfig = new BinanceKlineConfig();
        BeanUtils.copyProperties(updateDto, binanceKlineConfig);
        boolean success = binanceKlineConfigService.updateById(binanceKlineConfig);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取Binance K线同步配置表列表
     *
     * @param queryDto 查询参数
     * @return Binance K线同步配置表列表
     */
    @GetMapping
    @Operation(summary = "获取Binance K线同步配置表列表")
    public Result<List<BinanceKlineConfig>> list(@Parameter(description = "查询参数") BinanceKlineConfigQueryDto queryDto) {
        List<BinanceKlineConfig> list = binanceKlineConfigService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取Binance K线同步配置表详情
     *
     * @param id Binance K线同步配置表ID
     * @return Binance K线同步配置表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取Binance K线同步配置表详情")
    public Result<BinanceKlineConfig> getInfo(@PathVariable @Parameter(description = "Binance K线同步配置表ID") Long id) {
        BinanceKlineConfig entity = binanceKlineConfigService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询Binance K线同步配置表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询Binance K线同步配置表列表")
    public Result<Page<BinanceKlineConfig>> page(@Parameter(description = "分页信息") Page<BinanceKlineConfig> page, @Parameter(description = "查询参数") BinanceKlineConfigQueryDto queryDto) {
        Page<BinanceKlineConfig> pageResult = binanceKlineConfigService.page(page);
        return Result.success(pageResult);
    }

}
