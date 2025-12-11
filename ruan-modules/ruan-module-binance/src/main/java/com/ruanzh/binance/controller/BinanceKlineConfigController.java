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
import com.ruanzh.binance.entity.dto.BinanceKlineConfigCR;
import com.ruanzh.binance.entity.dto.BinanceKlineConfigUR;
import jakarta.validation.Valid;

/**
 * Binance K线同步配置表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "Binance K线同步配置表接口")
@RequestMapping("/api/binanceKlineConfig")
@RequiredArgsConstructor
public class BinanceKlineConfigController {

    private final BinanceKlineConfigService binanceKlineConfigService;

    /**
     * 保存Binance K线同步配置表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增Binance K线同步配置表")
    public boolean add(@Valid @RequestBody @Parameter(description = "Binance K线同步配置表") BinanceKlineConfigCR cr) {
        BinanceKlineConfig binanceKlineConfig = new BinanceKlineConfig();
        BeanUtils.copyProperties(cr, binanceKlineConfig);
        return binanceKlineConfigService.save(binanceKlineConfig);
    }

    /**
     * 根据主键删除Binance K线同步配置表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除Binance K线同步配置表")
    public boolean remove(@PathVariable @Parameter(description = "Binance K线同步配置表主键") Long id) {
        return binanceKlineConfigService.removeById(id);
    }

    /**
     * 根据主键更新Binance K线同步配置表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新Binance K线同步配置表")
    public boolean update(@Valid @RequestBody @Parameter(description = "Binance K线同步配置表") BinanceKlineConfigUR ur) {

        BinanceKlineConfig binanceKlineConfig = new BinanceKlineConfig();
        BeanUtils.copyProperties(ur, binanceKlineConfig);
        return binanceKlineConfigService.updateById(binanceKlineConfig);
    }

    /**
     * 查询所有Binance K线同步配置表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有Binance K线同步配置表")
    public List<BinanceKlineConfig> list() {
        return binanceKlineConfigService.list();
    }

    /**
     * 根据主键获取Binance K线同步配置表。
     *
     * @param id Binance K线同步配置表主键
     * @return Binance K线同步配置表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取Binance K线同步配置表")
    public BinanceKlineConfig getInfo(@PathVariable @Parameter(description = "Binance K线同步配置表主键") Long id) {
        return binanceKlineConfigService.getById(id);
    }

    /**
     * 分页查询Binance K线同步配置表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询Binance K线同步配置表")
    public Page<BinanceKlineConfig> page(@Parameter(description = "分页信息") Page<BinanceKlineConfig> page) {
        return binanceKlineConfigService.page(page);
    }

}
