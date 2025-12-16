package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceSymbol;
import com.ruanzh.binance.service.BinanceSymbolService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceSymbolCreateDto;
import com.ruanzh.binance.entity.dto.BinanceSymbolUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceSymbolQueryDto;
import jakarta.validation.Valid;

/**
 * 交易对信息表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "交易对信息表管理接口")
@RequestMapping("/api/binanceSymbol")
@RequiredArgsConstructor
public class BinanceSymbolController {

    private final BinanceSymbolService binanceSymbolService;

    /**
     * 创建交易对信息表。
     *
     * @param createDto 交易对信息表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建交易对信息表")
    public boolean add(@Valid @RequestBody @Parameter(description = "交易对信息表创建参数") BinanceSymbolCreateDto createDto) {
        BinanceSymbol binanceSymbol = new BinanceSymbol();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, binanceSymbol); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceSymbolService.save(binanceSymbol);
    }

    /**
     * 删除交易对信息表。
     *
     * @param id 交易对信息表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除交易对信息表")
    public boolean remove(@PathVariable @Parameter(description = "交易对信息表ID") Long id) {
        return binanceSymbolService.removeById(id);
    }

    /**
     * 更新交易对信息表信息。
     *
     * @param updateDto 交易对信息表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新交易对信息表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "交易对信息表更新参数") BinanceSymbolUpdateDto updateDto) {

        BinanceSymbol binanceSymbol = new BinanceSymbol();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, binanceSymbol); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceSymbolService.updateById(binanceSymbol);
    }

    /**
     * 获取交易对信息表列表。
     *
     * @param queryDto 查询参数
     * @return 交易对信息表列表
     */
    @GetMapping
    @Operation(summary = "获取交易对信息表列表")
    public List<BinanceSymbol> list(@Parameter(description = "查询参数") BinanceSymbolQueryDto queryDto) {
        return binanceSymbolService.list();
    }

    /**
     * 根据ID获取交易对信息表详情。
     *
     * @param id 交易对信息表ID
     * @return 交易对信息表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取交易对信息表详情")
    public BinanceSymbol getInfo(@PathVariable @Parameter(description = "交易对信息表ID") Long id) {
        return binanceSymbolService.getById(id);
    }

    /**
     * 分页查询交易对信息表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询交易对信息表列表")
    public Page<BinanceSymbol> page(@Parameter(description = "分页信息") Page<BinanceSymbol> page, @Parameter(description = "查询参数") BinanceSymbolQueryDto queryDto) {
        return binanceSymbolService.page(page);
    }

}
