package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceOrder;
import com.ruanzh.binance.service.BinanceOrderService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceOrderCR;
import com.ruanzh.binance.entity.dto.BinanceOrderUR;
import jakarta.validation.Valid;

/**
 * 订单表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "订单表接口")
@RequestMapping("/api/binanceOrder")
@RequiredArgsConstructor
public class BinanceOrderController {

    private final BinanceOrderService binanceOrderService;

    /**
     * 保存订单表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增订单表")
    public boolean add(@Valid @RequestBody @Parameter(description = "订单表") BinanceOrderCR cr) {
        BinanceOrder binanceOrder = new BinanceOrder();
        BeanUtils.copyProperties(cr, binanceOrder);
        return binanceOrderService.save(binanceOrder);
    }

    /**
     * 根据主键删除订单表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除订单表")
    public boolean remove(@PathVariable @Parameter(description = "订单表主键") Long id) {
        return binanceOrderService.removeById(id);
    }

    /**
     * 根据主键更新订单表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新订单表")
    public boolean update(@Valid @RequestBody @Parameter(description = "订单表") BinanceOrderUR ur) {

        BinanceOrder binanceOrder = new BinanceOrder();
        BeanUtils.copyProperties(ur, binanceOrder);
        return binanceOrderService.updateById(binanceOrder);
    }

    /**
     * 查询所有订单表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有订单表")
    public List<BinanceOrder> list() {
        return binanceOrderService.list();
    }

    /**
     * 根据主键获取订单表。
     *
     * @param id 订单表主键
     * @return 订单表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取订单表")
    public BinanceOrder getInfo(@PathVariable @Parameter(description = "订单表主键") Long id) {
        return binanceOrderService.getById(id);
    }

    /**
     * 分页查询订单表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询订单表")
    public Page<BinanceOrder> page(@Parameter(description = "分页信息") Page<BinanceOrder> page) {
        return binanceOrderService.page(page);
    }

}
