package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceSymbol;
import com.ruanzh.binance.service.BinanceSymbolService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceSymbolCR;
import com.ruanzh.binance.entity.dto.BinanceSymbolUR;
import jakarta.validation.Valid;

/**
 * 交易对信息表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "交易对信息表接口")
@RequestMapping("/api/binanceSymbol")
@RequiredArgsConstructor
public class BinanceSymbolController {

    private final BinanceSymbolService binanceSymbolService;

    /**
     * 保存交易对信息表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增交易对信息表")
    public boolean add(@Valid @RequestBody @Parameter(description = "交易对信息表") BinanceSymbolCR cr) {
        BinanceSymbol binanceSymbol = new BinanceSymbol();
        BeanUtils.copyProperties(cr, binanceSymbol);
        return binanceSymbolService.save(binanceSymbol);
    }

    /**
     * 根据主键删除交易对信息表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除交易对信息表")
    public boolean remove(@PathVariable @Parameter(description = "交易对信息表主键") Long id) {
        return binanceSymbolService.removeById(id);
    }

    /**
     * 根据主键更新交易对信息表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新交易对信息表")
    public boolean update(@Valid @RequestBody @Parameter(description = "交易对信息表") BinanceSymbolUR ur) {

        BinanceSymbol binanceSymbol = new BinanceSymbol();
        BeanUtils.copyProperties(ur, binanceSymbol);
        return binanceSymbolService.updateById(binanceSymbol);
    }

    /**
     * 查询所有交易对信息表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有交易对信息表")
    public List<BinanceSymbol> list() {
        return binanceSymbolService.list();
    }

    /**
     * 根据主键获取交易对信息表。
     *
     * @param id 交易对信息表主键
     * @return 交易对信息表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取交易对信息表")
    public BinanceSymbol getInfo(@PathVariable @Parameter(description = "交易对信息表主键") Long id) {
        return binanceSymbolService.getById(id);
    }

    /**
     * 分页查询交易对信息表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询交易对信息表")
    public Page<BinanceSymbol> page(@Parameter(description = "分页信息") Page<BinanceSymbol> page) {
        return binanceSymbolService.page(page);
    }

}
