package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceTrade;
import com.ruanzh.binance.service.BinanceTradeService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceTradeCR;
import com.ruanzh.binance.entity.dto.BinanceTradeUR;
import jakarta.validation.Valid;

/**
 * 成交记录表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "成交记录表接口")
@RequestMapping("/api/binanceTrade")
@RequiredArgsConstructor
public class BinanceTradeController {

    private final BinanceTradeService binanceTradeService;

    /**
     * 保存成交记录表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增成交记录表")
    public boolean add(@Valid @RequestBody @Parameter(description = "成交记录表") BinanceTradeCR cr) {
        BinanceTrade binanceTrade = new BinanceTrade();
        BeanUtils.copyProperties(cr, binanceTrade);
        return binanceTradeService.save(binanceTrade);
    }

    /**
     * 根据主键删除成交记录表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除成交记录表")
    public boolean remove(@PathVariable @Parameter(description = "成交记录表主键") Long id) {
        return binanceTradeService.removeById(id);
    }

    /**
     * 根据主键更新成交记录表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新成交记录表")
    public boolean update(@Valid @RequestBody @Parameter(description = "成交记录表") BinanceTradeUR ur) {

        BinanceTrade binanceTrade = new BinanceTrade();
        BeanUtils.copyProperties(ur, binanceTrade);
        return binanceTradeService.updateById(binanceTrade);
    }

    /**
     * 查询所有成交记录表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有成交记录表")
    public List<BinanceTrade> list() {
        return binanceTradeService.list();
    }

    /**
     * 根据主键获取成交记录表。
     *
     * @param id 成交记录表主键
     * @return 成交记录表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取成交记录表")
    public BinanceTrade getInfo(@PathVariable @Parameter(description = "成交记录表主键") Long id) {
        return binanceTradeService.getById(id);
    }

    /**
     * 分页查询成交记录表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询成交记录表")
    public Page<BinanceTrade> page(@Parameter(description = "分页信息") Page<BinanceTrade> page) {
        return binanceTradeService.page(page);
    }

}
