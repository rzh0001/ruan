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
import com.ruanzh.binance.entity.dto.BinanceMarginBalanceCR;
import com.ruanzh.binance.entity.dto.BinanceMarginBalanceUR;
import jakarta.validation.Valid;

/**
 * 杠杆余额表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "杠杆余额表接口")
@RequestMapping("/api/binanceMarginBalance")
@RequiredArgsConstructor
public class BinanceMarginBalanceController {

    private final BinanceMarginBalanceService binanceMarginBalanceService;

    /**
     * 保存杠杆余额表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增杠杆余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "杠杆余额表") BinanceMarginBalanceCR cr) {
        BinanceMarginBalance binanceMarginBalance = new BinanceMarginBalance();
        BeanUtils.copyProperties(cr, binanceMarginBalance);
        return binanceMarginBalanceService.save(binanceMarginBalance);
    }

    /**
     * 根据主键删除杠杆余额表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除杠杆余额表")
    public boolean remove(@PathVariable @Parameter(description = "杠杆余额表主键") Long id) {
        return binanceMarginBalanceService.removeById(id);
    }

    /**
     * 根据主键更新杠杆余额表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新杠杆余额表")
    public boolean update(@Valid @RequestBody @Parameter(description = "杠杆余额表") BinanceMarginBalanceUR ur) {

        BinanceMarginBalance binanceMarginBalance = new BinanceMarginBalance();
        BeanUtils.copyProperties(ur, binanceMarginBalance);
        return binanceMarginBalanceService.updateById(binanceMarginBalance);
    }

    /**
     * 查询所有杠杆余额表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有杠杆余额表")
    public List<BinanceMarginBalance> list() {
        return binanceMarginBalanceService.list();
    }

    /**
     * 根据主键获取杠杆余额表。
     *
     * @param id 杠杆余额表主键
     * @return 杠杆余额表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取杠杆余额表")
    public BinanceMarginBalance getInfo(@PathVariable @Parameter(description = "杠杆余额表主键") Long id) {
        return binanceMarginBalanceService.getById(id);
    }

    /**
     * 分页查询杠杆余额表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询杠杆余额表")
    public Page<BinanceMarginBalance> page(@Parameter(description = "分页信息") Page<BinanceMarginBalance> page) {
        return binanceMarginBalanceService.page(page);
    }

}
