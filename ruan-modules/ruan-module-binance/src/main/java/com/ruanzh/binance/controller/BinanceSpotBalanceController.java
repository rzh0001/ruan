package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceSpotBalance;
import com.ruanzh.binance.service.BinanceSpotBalanceService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceSpotBalanceCR;
import com.ruanzh.binance.entity.dto.BinanceSpotBalanceUR;
import jakarta.validation.Valid;

/**
 * 现货余额表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "现货余额表接口")
@RequestMapping("/api/binanceSpotBalance")
@RequiredArgsConstructor
public class BinanceSpotBalanceController {

    private final BinanceSpotBalanceService binanceSpotBalanceService;

    /**
     * 保存现货余额表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增现货余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "现货余额表") BinanceSpotBalanceCR cr) {
        BinanceSpotBalance binanceSpotBalance = new BinanceSpotBalance();
        BeanUtils.copyProperties(cr, binanceSpotBalance);
        return binanceSpotBalanceService.save(binanceSpotBalance);
    }

    /**
     * 根据主键删除现货余额表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除现货余额表")
    public boolean remove(@PathVariable @Parameter(description = "现货余额表主键") Long id) {
        return binanceSpotBalanceService.removeById(id);
    }

    /**
     * 根据主键更新现货余额表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新现货余额表")
    public boolean update(@Valid @RequestBody @Parameter(description = "现货余额表") BinanceSpotBalanceUR ur) {

        BinanceSpotBalance binanceSpotBalance = new BinanceSpotBalance();
        BeanUtils.copyProperties(ur, binanceSpotBalance);
        return binanceSpotBalanceService.updateById(binanceSpotBalance);
    }

    /**
     * 查询所有现货余额表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有现货余额表")
    public List<BinanceSpotBalance> list() {
        return binanceSpotBalanceService.list();
    }

    /**
     * 根据主键获取现货余额表。
     *
     * @param id 现货余额表主键
     * @return 现货余额表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取现货余额表")
    public BinanceSpotBalance getInfo(@PathVariable @Parameter(description = "现货余额表主键") Long id) {
        return binanceSpotBalanceService.getById(id);
    }

    /**
     * 分页查询现货余额表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询现货余额表")
    public Page<BinanceSpotBalance> page(@Parameter(description = "分页信息") Page<BinanceSpotBalance> page) {
        return binanceSpotBalanceService.page(page);
    }

}
