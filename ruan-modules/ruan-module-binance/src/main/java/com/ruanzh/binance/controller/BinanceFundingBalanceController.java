package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceFundingBalance;
import com.ruanzh.binance.service.BinanceFundingBalanceService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceFundingBalanceCreateDto;
import com.ruanzh.binance.entity.dto.BinanceFundingBalanceUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceFundingBalanceQueryDto;
import jakarta.validation.Valid;

/**
 * Binance资金账户余额表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "Binance资金账户余额表管理接口")
@RequestMapping("/api/binanceFundingBalance")
@RequiredArgsConstructor
public class BinanceFundingBalanceController {

    private final BinanceFundingBalanceService binanceFundingBalanceService;

    /**
     * 创建Binance资金账户余额表。
     *
     * @param createDto Binance资金账户余额表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建Binance资金账户余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "Binance资金账户余额表创建参数") BinanceFundingBalanceCreateDto createDto) {
        BinanceFundingBalance binanceFundingBalance = new BinanceFundingBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, binanceFundingBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceFundingBalanceService.save(binanceFundingBalance);
    }

    /**
     * 删除Binance资金账户余额表。
     *
     * @param id Binance资金账户余额表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除Binance资金账户余额表")
    public boolean remove(@PathVariable @Parameter(description = "Binance资金账户余额表ID") Long id) {
        return binanceFundingBalanceService.removeById(id);
    }

    /**
     * 更新Binance资金账户余额表信息。
     *
     * @param updateDto Binance资金账户余额表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新Binance资金账户余额表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "Binance资金账户余额表更新参数") BinanceFundingBalanceUpdateDto updateDto) {

        BinanceFundingBalance binanceFundingBalance = new BinanceFundingBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, binanceFundingBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceFundingBalanceService.updateById(binanceFundingBalance);
    }

    /**
     * 获取Binance资金账户余额表列表。
     *
     * @param queryDto 查询参数
     * @return Binance资金账户余额表列表
     */
    @GetMapping
    @Operation(summary = "获取Binance资金账户余额表列表")
    public List<BinanceFundingBalance> list(@Parameter(description = "查询参数") BinanceFundingBalanceQueryDto queryDto) {
        return binanceFundingBalanceService.list();
    }

    /**
     * 根据ID获取Binance资金账户余额表详情。
     *
     * @param id Binance资金账户余额表ID
     * @return Binance资金账户余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取Binance资金账户余额表详情")
    public BinanceFundingBalance getInfo(@PathVariable @Parameter(description = "Binance资金账户余额表ID") Long id) {
        return binanceFundingBalanceService.getById(id);
    }

    /**
     * 分页查询Binance资金账户余额表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询Binance资金账户余额表列表")
    public Page<BinanceFundingBalance> page(@Parameter(description = "分页信息") Page<BinanceFundingBalance> page, @Parameter(description = "查询参数") BinanceFundingBalanceQueryDto queryDto) {
        return binanceFundingBalanceService.page(page);
    }

}
