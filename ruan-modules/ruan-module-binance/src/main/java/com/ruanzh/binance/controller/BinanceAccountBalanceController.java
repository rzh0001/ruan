package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceAccountBalance;
import com.ruanzh.binance.service.BinanceAccountBalanceService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceAccountBalanceCR;
import com.ruanzh.binance.entity.dto.BinanceAccountBalanceUR;
import jakarta.validation.Valid;

/**
 * 账户余额表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "账户余额表接口")
@RequestMapping("/api/binanceAccountBalance")
@RequiredArgsConstructor
public class BinanceAccountBalanceController {

    private final BinanceAccountBalanceService binanceAccountBalanceService;

    /**
     * 保存账户余额表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增账户余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "账户余额表") BinanceAccountBalanceCR cr) {
        BinanceAccountBalance binanceAccountBalance = new BinanceAccountBalance();
        BeanUtils.copyProperties(cr, binanceAccountBalance);
        return binanceAccountBalanceService.save(binanceAccountBalance);
    }

    /**
     * 根据主键删除账户余额表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除账户余额表")
    public boolean remove(@PathVariable @Parameter(description = "账户余额表主键") Long id) {
        return binanceAccountBalanceService.removeById(id);
    }

    /**
     * 根据主键更新账户余额表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新账户余额表")
    public boolean update(@Valid @RequestBody @Parameter(description = "账户余额表") BinanceAccountBalanceUR ur) {

        BinanceAccountBalance binanceAccountBalance = new BinanceAccountBalance();
        BeanUtils.copyProperties(ur, binanceAccountBalance);
        return binanceAccountBalanceService.updateById(binanceAccountBalance);
    }

    /**
     * 查询所有账户余额表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有账户余额表")
    public List<BinanceAccountBalance> list() {
        return binanceAccountBalanceService.list();
    }

    /**
     * 根据主键获取账户余额表。
     *
     * @param id 账户余额表主键
     * @return 账户余额表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取账户余额表")
    public BinanceAccountBalance getInfo(@PathVariable @Parameter(description = "账户余额表主键") Long id) {
        return binanceAccountBalanceService.getById(id);
    }

    /**
     * 分页查询账户余额表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询账户余额表")
    public Page<BinanceAccountBalance> page(@Parameter(description = "分页信息") Page<BinanceAccountBalance> page) {
        return binanceAccountBalanceService.page(page);
    }

}
