package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceEarnBalance;
import com.ruanzh.binance.service.BinanceEarnBalanceService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceEarnBalanceCR;
import com.ruanzh.binance.entity.dto.BinanceEarnBalanceUR;
import jakarta.validation.Valid;

/**
 * 理财余额表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "理财余额表接口")
@RequestMapping("/api/binanceEarnBalance")
@RequiredArgsConstructor
public class BinanceEarnBalanceController {

    private final BinanceEarnBalanceService binanceEarnBalanceService;

    /**
     * 保存理财余额表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增理财余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "理财余额表") BinanceEarnBalanceCR cr) {
        BinanceEarnBalance binanceEarnBalance = new BinanceEarnBalance();
        BeanUtils.copyProperties(cr, binanceEarnBalance);
        return binanceEarnBalanceService.save(binanceEarnBalance);
    }

    /**
     * 根据主键删除理财余额表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除理财余额表")
    public boolean remove(@PathVariable @Parameter(description = "理财余额表主键") Long id) {
        return binanceEarnBalanceService.removeById(id);
    }

    /**
     * 根据主键更新理财余额表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新理财余额表")
    public boolean update(@Valid @RequestBody @Parameter(description = "理财余额表") BinanceEarnBalanceUR ur) {

        BinanceEarnBalance binanceEarnBalance = new BinanceEarnBalance();
        BeanUtils.copyProperties(ur, binanceEarnBalance);
        return binanceEarnBalanceService.updateById(binanceEarnBalance);
    }

    /**
     * 查询所有理财余额表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有理财余额表")
    public List<BinanceEarnBalance> list() {
        return binanceEarnBalanceService.list();
    }

    /**
     * 根据主键获取理财余额表。
     *
     * @param id 理财余额表主键
     * @return 理财余额表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取理财余额表")
    public BinanceEarnBalance getInfo(@PathVariable @Parameter(description = "理财余额表主键") Long id) {
        return binanceEarnBalanceService.getById(id);
    }

    /**
     * 分页查询理财余额表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询理财余额表")
    public Page<BinanceEarnBalance> page(@Parameter(description = "分页信息") Page<BinanceEarnBalance> page) {
        return binanceEarnBalanceService.page(page);
    }

}
