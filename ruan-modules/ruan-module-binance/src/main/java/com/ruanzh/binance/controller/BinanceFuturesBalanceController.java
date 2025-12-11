package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceFuturesBalance;
import com.ruanzh.binance.service.BinanceFuturesBalanceService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceFuturesBalanceCR;
import com.ruanzh.binance.entity.dto.BinanceFuturesBalanceUR;
import jakarta.validation.Valid;

/**
 * 合约余额表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "合约余额表接口")
@RequestMapping("/api/binanceFuturesBalance")
@RequiredArgsConstructor
public class BinanceFuturesBalanceController {

    private final BinanceFuturesBalanceService binanceFuturesBalanceService;

    /**
     * 保存合约余额表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增合约余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "合约余额表") BinanceFuturesBalanceCR cr) {
        BinanceFuturesBalance binanceFuturesBalance = new BinanceFuturesBalance();
        BeanUtils.copyProperties(cr, binanceFuturesBalance);
        return binanceFuturesBalanceService.save(binanceFuturesBalance);
    }

    /**
     * 根据主键删除合约余额表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除合约余额表")
    public boolean remove(@PathVariable @Parameter(description = "合约余额表主键") Long id) {
        return binanceFuturesBalanceService.removeById(id);
    }

    /**
     * 根据主键更新合约余额表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新合约余额表")
    public boolean update(@Valid @RequestBody @Parameter(description = "合约余额表") BinanceFuturesBalanceUR ur) {

        BinanceFuturesBalance binanceFuturesBalance = new BinanceFuturesBalance();
        BeanUtils.copyProperties(ur, binanceFuturesBalance);
        return binanceFuturesBalanceService.updateById(binanceFuturesBalance);
    }

    /**
     * 查询所有合约余额表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有合约余额表")
    public List<BinanceFuturesBalance> list() {
        return binanceFuturesBalanceService.list();
    }

    /**
     * 根据主键获取合约余额表。
     *
     * @param id 合约余额表主键
     * @return 合约余额表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取合约余额表")
    public BinanceFuturesBalance getInfo(@PathVariable @Parameter(description = "合约余额表主键") Long id) {
        return binanceFuturesBalanceService.getById(id);
    }

    /**
     * 分页查询合约余额表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询合约余额表")
    public Page<BinanceFuturesBalance> page(@Parameter(description = "分页信息") Page<BinanceFuturesBalance> page) {
        return binanceFuturesBalanceService.page(page);
    }

}
