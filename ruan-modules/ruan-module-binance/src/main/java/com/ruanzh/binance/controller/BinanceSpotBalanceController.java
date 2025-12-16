package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceSpotBalance;
import com.ruanzh.binance.service.BinanceSpotBalanceService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceSpotBalanceCreateDto;
import com.ruanzh.binance.entity.dto.BinanceSpotBalanceUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceSpotBalanceQueryDto;
import jakarta.validation.Valid;

/**
 * 现货余额表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "现货余额表管理接口")
@RequestMapping("/api/binanceSpotBalance")
@RequiredArgsConstructor
public class BinanceSpotBalanceController {

    private final BinanceSpotBalanceService binanceSpotBalanceService;

    /**
     * 创建现货余额表。
     *
     * @param createDto 现货余额表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建现货余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "现货余额表创建参数") BinanceSpotBalanceCreateDto createDto) {
        BinanceSpotBalance binanceSpotBalance = new BinanceSpotBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, binanceSpotBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceSpotBalanceService.save(binanceSpotBalance);
    }

    /**
     * 删除现货余额表。
     *
     * @param id 现货余额表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除现货余额表")
    public boolean remove(@PathVariable @Parameter(description = "现货余额表ID") Long id) {
        return binanceSpotBalanceService.removeById(id);
    }

    /**
     * 更新现货余额表信息。
     *
     * @param updateDto 现货余额表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新现货余额表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "现货余额表更新参数") BinanceSpotBalanceUpdateDto updateDto) {

        BinanceSpotBalance binanceSpotBalance = new BinanceSpotBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, binanceSpotBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceSpotBalanceService.updateById(binanceSpotBalance);
    }

    /**
     * 获取现货余额表列表。
     *
     * @param queryDto 查询参数
     * @return 现货余额表列表
     */
    @GetMapping
    @Operation(summary = "获取现货余额表列表")
    public List<BinanceSpotBalance> list(@Parameter(description = "查询参数") BinanceSpotBalanceQueryDto queryDto) {
        return binanceSpotBalanceService.list();
    }

    /**
     * 根据ID获取现货余额表详情。
     *
     * @param id 现货余额表ID
     * @return 现货余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取现货余额表详情")
    public BinanceSpotBalance getInfo(@PathVariable @Parameter(description = "现货余额表ID") Long id) {
        return binanceSpotBalanceService.getById(id);
    }

    /**
     * 分页查询现货余额表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询现货余额表列表")
    public Page<BinanceSpotBalance> page(@Parameter(description = "分页信息") Page<BinanceSpotBalance> page, @Parameter(description = "查询参数") BinanceSpotBalanceQueryDto queryDto) {
        return binanceSpotBalanceService.page(page);
    }

}
