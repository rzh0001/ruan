package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceAccount;
import com.ruanzh.binance.service.BinanceAccountService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceAccountCreateDto;
import com.ruanzh.binance.entity.dto.BinanceAccountUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceAccountQueryDto;
import jakarta.validation.Valid;

/**
 * Binance账户表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "Binance账户表管理接口")
@RequestMapping("/api/binanceAccount")
@RequiredArgsConstructor
public class BinanceAccountController {

    private final BinanceAccountService binanceAccountService;

    /**
     * 创建Binance账户表。
     *
     * @param createDto Binance账户表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建Binance账户表")
    public boolean add(@Valid @RequestBody @Parameter(description = "Binance账户表创建参数") BinanceAccountCreateDto createDto) {
        BinanceAccount binanceAccount = new BinanceAccount();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, binanceAccount); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceAccountService.save(binanceAccount);
    }

    /**
     * 删除Binance账户表。
     *
     * @param id Binance账户表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除Binance账户表")
    public boolean remove(@PathVariable @Parameter(description = "Binance账户表ID") Long id) {
        return binanceAccountService.removeById(id);
    }

    /**
     * 更新Binance账户表信息。
     *
     * @param updateDto Binance账户表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新Binance账户表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "Binance账户表更新参数") BinanceAccountUpdateDto updateDto) {

        BinanceAccount binanceAccount = new BinanceAccount();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, binanceAccount); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceAccountService.updateById(binanceAccount);
    }

    /**
     * 获取Binance账户表列表。
     *
     * @param queryDto 查询参数
     * @return Binance账户表列表
     */
    @GetMapping
    @Operation(summary = "获取Binance账户表列表")
    public List<BinanceAccount> list(@Parameter(description = "查询参数") BinanceAccountQueryDto queryDto) {
        return binanceAccountService.list();
    }

    /**
     * 根据ID获取Binance账户表详情。
     *
     * @param id Binance账户表ID
     * @return Binance账户表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取Binance账户表详情")
    public BinanceAccount getInfo(@PathVariable @Parameter(description = "Binance账户表ID") Long id) {
        return binanceAccountService.getById(id);
    }

    /**
     * 分页查询Binance账户表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询Binance账户表列表")
    public Page<BinanceAccount> page(@Parameter(description = "分页信息") Page<BinanceAccount> page, @Parameter(description = "查询参数") BinanceAccountQueryDto queryDto) {
        return binanceAccountService.page(page);
    }

}
