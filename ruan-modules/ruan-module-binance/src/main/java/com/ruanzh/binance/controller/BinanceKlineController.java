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
import com.ruanzh.binance.entity.dto.BinanceKlineCR;
import com.ruanzh.binance.entity.dto.BinanceKlineUR;
import jakarta.validation.Valid;

/**
 * K线数据表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "K线数据表接口")
@RequestMapping("/api/binanceKline")
@RequiredArgsConstructor
public class BinanceKlineController {

    private final BinanceKlineService binanceKlineService;

    /**
     * 保存K线数据表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增K线数据表")
    public boolean add(@Valid @RequestBody @Parameter(description = "K线数据表") BinanceKlineCR cr) {
        BinanceKline binanceKline = new BinanceKline();
        BeanUtils.copyProperties(cr, binanceKline);
        return binanceKlineService.save(binanceKline);
    }

    /**
     * 根据主键删除K线数据表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除K线数据表")
    public boolean remove(@PathVariable @Parameter(description = "K线数据表主键") Long id) {
        return binanceKlineService.removeById(id);
    }

    /**
     * 根据主键更新K线数据表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新K线数据表")
    public boolean update(@Valid @RequestBody @Parameter(description = "K线数据表") BinanceKlineUR ur) {

        BinanceKline binanceKline = new BinanceKline();
        BeanUtils.copyProperties(ur, binanceKline);
        return binanceKlineService.updateById(binanceKline);
    }

    /**
     * 查询所有K线数据表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有K线数据表")
    public List<BinanceKline> list() {
        return binanceKlineService.list();
    }

    /**
     * 根据主键获取K线数据表。
     *
     * @param id K线数据表主键
     * @return K线数据表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取K线数据表")
    public BinanceKline getInfo(@PathVariable @Parameter(description = "K线数据表主键") Long id) {
        return binanceKlineService.getById(id);
    }

    /**
     * 分页查询K线数据表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询K线数据表")
    public Page<BinanceKline> page(@Parameter(description = "分页信息") Page<BinanceKline> page) {
        return binanceKlineService.page(page);
    }

}
