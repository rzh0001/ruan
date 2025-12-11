package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceAccount;
import com.ruanzh.binance.service.BinanceAccountService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceAccountCR;
import com.ruanzh.binance.entity.dto.BinanceAccountUR;
import jakarta.validation.Valid;

/**
 * Binance账户表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "Binance账户表接口")
@RequestMapping("/api/binanceAccount")
@RequiredArgsConstructor
public class BinanceAccountController {

    private final BinanceAccountService binanceAccountService;

    /**
     * 保存Binance账户表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增Binance账户表")
    public boolean add(@Valid @RequestBody @Parameter(description = "Binance账户表") BinanceAccountCR cr) {
        BinanceAccount binanceAccount = new BinanceAccount();
        BeanUtils.copyProperties(cr, binanceAccount);
        return binanceAccountService.save(binanceAccount);
    }

    /**
     * 根据主键删除Binance账户表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除Binance账户表")
    public boolean remove(@PathVariable @Parameter(description = "Binance账户表主键") Long id) {
        return binanceAccountService.removeById(id);
    }

    /**
     * 根据主键更新Binance账户表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新Binance账户表")
    public boolean update(@Valid @RequestBody @Parameter(description = "Binance账户表") BinanceAccountUR ur) {

        BinanceAccount binanceAccount = new BinanceAccount();
        BeanUtils.copyProperties(ur, binanceAccount);
        return binanceAccountService.updateById(binanceAccount);
    }

    /**
     * 查询所有Binance账户表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有Binance账户表")
    public List<BinanceAccount> list() {
        return binanceAccountService.list();
    }

    /**
     * 根据主键获取Binance账户表。
     *
     * @param id Binance账户表主键
     * @return Binance账户表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取Binance账户表")
    public BinanceAccount getInfo(@PathVariable @Parameter(description = "Binance账户表主键") Long id) {
        return binanceAccountService.getById(id);
    }

    /**
     * 分页查询Binance账户表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询Binance账户表")
    public Page<BinanceAccount> page(@Parameter(description = "分页信息") Page<BinanceAccount> page) {
        return binanceAccountService.page(page);
    }

}
