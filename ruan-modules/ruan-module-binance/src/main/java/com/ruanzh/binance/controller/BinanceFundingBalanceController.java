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
import com.ruanzh.binance.entity.dto.BinanceFundingBalanceCR;
import com.ruanzh.binance.entity.dto.BinanceFundingBalanceUR;
import jakarta.validation.Valid;

/**
 * Binance资金账户余额表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "Binance资金账户余额表接口")
@RequestMapping("/api/binanceFundingBalance")
@RequiredArgsConstructor
public class BinanceFundingBalanceController {

    private final BinanceFundingBalanceService binanceFundingBalanceService;

    /**
     * 保存Binance资金账户余额表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增Binance资金账户余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "Binance资金账户余额表") BinanceFundingBalanceCR cr) {
        BinanceFundingBalance binanceFundingBalance = new BinanceFundingBalance();
        BeanUtils.copyProperties(cr, binanceFundingBalance);
        return binanceFundingBalanceService.save(binanceFundingBalance);
    }

    /**
     * 根据主键删除Binance资金账户余额表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除Binance资金账户余额表")
    public boolean remove(@PathVariable @Parameter(description = "Binance资金账户余额表主键") Long id) {
        return binanceFundingBalanceService.removeById(id);
    }

    /**
     * 根据主键更新Binance资金账户余额表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新Binance资金账户余额表")
    public boolean update(@Valid @RequestBody @Parameter(description = "Binance资金账户余额表") BinanceFundingBalanceUR ur) {

        BinanceFundingBalance binanceFundingBalance = new BinanceFundingBalance();
        BeanUtils.copyProperties(ur, binanceFundingBalance);
        return binanceFundingBalanceService.updateById(binanceFundingBalance);
    }

    /**
     * 查询所有Binance资金账户余额表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有Binance资金账户余额表")
    public List<BinanceFundingBalance> list() {
        return binanceFundingBalanceService.list();
    }

    /**
     * 根据主键获取Binance资金账户余额表。
     *
     * @param id Binance资金账户余额表主键
     * @return Binance资金账户余额表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取Binance资金账户余额表")
    public BinanceFundingBalance getInfo(@PathVariable @Parameter(description = "Binance资金账户余额表主键") Long id) {
        return binanceFundingBalanceService.getById(id);
    }

    /**
     * 分页查询Binance资金账户余额表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询Binance资金账户余额表")
    public Page<BinanceFundingBalance> page(@Parameter(description = "分页信息") Page<BinanceFundingBalance> page) {
        return binanceFundingBalanceService.page(page);
    }

}
