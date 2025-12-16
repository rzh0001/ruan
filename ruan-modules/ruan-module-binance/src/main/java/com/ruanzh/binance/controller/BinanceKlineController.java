package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceKline;
import com.ruanzh.binance.service.BinanceKlineService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceKlineCreateDto;
import com.ruanzh.binance.entity.dto.BinanceKlineUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceKlineQueryDto;
import jakarta.validation.Valid;

/**
 * K线数据表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "K线数据表管理接口")
@RequestMapping("/api/binanceKline")
@RequiredArgsConstructor
public class BinanceKlineController {

    private final BinanceKlineService binanceKlineService;

    /**
     * 创建K线数据表。
     *
     * @param createDto K线数据表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建K线数据表")
    public boolean add(@Valid @RequestBody @Parameter(description = "K线数据表创建参数") BinanceKlineCreateDto createDto) {
        BinanceKline binanceKline = new BinanceKline();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, binanceKline); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceKlineService.save(binanceKline);
    }

    /**
     * 删除K线数据表。
     *
     * @param id K线数据表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除K线数据表")
    public boolean remove(@PathVariable @Parameter(description = "K线数据表ID") Long id) {
        return binanceKlineService.removeById(id);
    }

    /**
     * 更新K线数据表信息。
     *
     * @param updateDto K线数据表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新K线数据表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "K线数据表更新参数") BinanceKlineUpdateDto updateDto) {

        BinanceKline binanceKline = new BinanceKline();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, binanceKline); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceKlineService.updateById(binanceKline);
    }

    /**
     * 获取K线数据表列表。
     *
     * @param queryDto 查询参数
     * @return K线数据表列表
     */
    @GetMapping
    @Operation(summary = "获取K线数据表列表")
    public List<BinanceKline> list(@Parameter(description = "查询参数") BinanceKlineQueryDto queryDto) {
        return binanceKlineService.list();
    }

    /**
     * 根据ID获取K线数据表详情。
     *
     * @param id K线数据表ID
     * @return K线数据表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取K线数据表详情")
    public BinanceKline getInfo(@PathVariable @Parameter(description = "K线数据表ID") Long id) {
        return binanceKlineService.getById(id);
    }

    /**
     * 分页查询K线数据表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询K线数据表列表")
    public Page<BinanceKline> page(@Parameter(description = "分页信息") Page<BinanceKline> page, @Parameter(description = "查询参数") BinanceKlineQueryDto queryDto) {
        return binanceKlineService.page(page);
    }

}
