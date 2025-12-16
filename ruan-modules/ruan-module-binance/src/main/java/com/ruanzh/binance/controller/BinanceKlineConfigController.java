package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceKlineConfig;
import com.ruanzh.binance.service.BinanceKlineConfigService;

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
 * Binance K线同步配置表管理控制层。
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
     * 创建Binance K线同步配置表。
     *
     * @param createDto Binance K线同步配置表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建Binance K线同步配置表")
    public boolean add(@Valid @RequestBody @Parameter(description = "Binance K线同步配置表创建参数") BinanceKlineConfigCreateDto createDto) {
        BinanceKlineConfig binanceKlineConfig = new BinanceKlineConfig();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, binanceKlineConfig); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceKlineConfigService.save(binanceKlineConfig);
    }

    /**
     * 删除Binance K线同步配置表。
     *
     * @param id Binance K线同步配置表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除Binance K线同步配置表")
    public boolean remove(@PathVariable @Parameter(description = "Binance K线同步配置表ID") Long id) {
        return binanceKlineConfigService.removeById(id);
    }

    /**
     * 更新Binance K线同步配置表信息。
     *
     * @param updateDto Binance K线同步配置表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新Binance K线同步配置表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "Binance K线同步配置表更新参数") BinanceKlineConfigUpdateDto updateDto) {

        BinanceKlineConfig binanceKlineConfig = new BinanceKlineConfig();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, binanceKlineConfig); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceKlineConfigService.updateById(binanceKlineConfig);
    }

    /**
     * 获取Binance K线同步配置表列表。
     *
     * @param queryDto 查询参数
     * @return Binance K线同步配置表列表
     */
    @GetMapping
    @Operation(summary = "获取Binance K线同步配置表列表")
    public List<BinanceKlineConfig> list(@Parameter(description = "查询参数") BinanceKlineConfigQueryDto queryDto) {
        return binanceKlineConfigService.list();
    }

    /**
     * 根据ID获取Binance K线同步配置表详情。
     *
     * @param id Binance K线同步配置表ID
     * @return Binance K线同步配置表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取Binance K线同步配置表详情")
    public BinanceKlineConfig getInfo(@PathVariable @Parameter(description = "Binance K线同步配置表ID") Long id) {
        return binanceKlineConfigService.getById(id);
    }

    /**
     * 分页查询Binance K线同步配置表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询Binance K线同步配置表列表")
    public Page<BinanceKlineConfig> page(@Parameter(description = "分页信息") Page<BinanceKlineConfig> page, @Parameter(description = "查询参数") BinanceKlineConfigQueryDto queryDto) {
        return binanceKlineConfigService.page(page);
    }

}
