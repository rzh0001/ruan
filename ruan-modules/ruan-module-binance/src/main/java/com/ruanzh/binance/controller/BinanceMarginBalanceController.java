package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceMarginBalance;
import com.ruanzh.binance.service.BinanceMarginBalanceService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceMarginBalanceCreateDto;
import com.ruanzh.binance.entity.dto.BinanceMarginBalanceUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceMarginBalanceQueryDto;
import jakarta.validation.Valid;

/**
 * 杠杆余额表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "杠杆余额表管理接口")
@RequestMapping("/api/binanceMarginBalance")
@RequiredArgsConstructor
public class BinanceMarginBalanceController {

    private final BinanceMarginBalanceService binanceMarginBalanceService;

    /**
     * 创建杠杆余额表。
     *
     * @param createDto 杠杆余额表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建杠杆余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "杠杆余额表创建参数") BinanceMarginBalanceCreateDto createDto) {
        BinanceMarginBalance binanceMarginBalance = new BinanceMarginBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, binanceMarginBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceMarginBalanceService.save(binanceMarginBalance);
    }

    /**
     * 删除杠杆余额表。
     *
     * @param id 杠杆余额表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除杠杆余额表")
    public boolean remove(@PathVariable @Parameter(description = "杠杆余额表ID") Long id) {
        return binanceMarginBalanceService.removeById(id);
    }

    /**
     * 更新杠杆余额表信息。
     *
     * @param updateDto 杠杆余额表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新杠杆余额表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "杠杆余额表更新参数") BinanceMarginBalanceUpdateDto updateDto) {

        BinanceMarginBalance binanceMarginBalance = new BinanceMarginBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, binanceMarginBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceMarginBalanceService.updateById(binanceMarginBalance);
    }

    /**
     * 获取杠杆余额表列表。
     *
     * @param queryDto 查询参数
     * @return 杠杆余额表列表
     */
    @GetMapping
    @Operation(summary = "获取杠杆余额表列表")
    public List<BinanceMarginBalance> list(@Parameter(description = "查询参数") BinanceMarginBalanceQueryDto queryDto) {
        return binanceMarginBalanceService.list();
    }

    /**
     * 根据ID获取杠杆余额表详情。
     *
     * @param id 杠杆余额表ID
     * @return 杠杆余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取杠杆余额表详情")
    public BinanceMarginBalance getInfo(@PathVariable @Parameter(description = "杠杆余额表ID") Long id) {
        return binanceMarginBalanceService.getById(id);
    }

    /**
     * 分页查询杠杆余额表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询杠杆余额表列表")
    public Page<BinanceMarginBalance> page(@Parameter(description = "分页信息") Page<BinanceMarginBalance> page, @Parameter(description = "查询参数") BinanceMarginBalanceQueryDto queryDto) {
        return binanceMarginBalanceService.page(page);
    }

}
