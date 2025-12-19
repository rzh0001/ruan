package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceSymbol;
import com.ruanzh.binance.service.BinanceSymbolService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceSymbolCreateDto;
import com.ruanzh.binance.entity.dto.BinanceSymbolUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceSymbolQueryDto;
import jakarta.validation.Valid;

/**
 * 交易对信息表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "交易对信息表管理接口")
@RequestMapping("/api/binanceSymbol")
@RequiredArgsConstructor
public class BinanceSymbolController {

    private final BinanceSymbolService binanceSymbolService;

    /**
     * 创建交易对信息表
     *
     * @param createDto 交易对信息表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建交易对信息表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "交易对信息表创建参数") BinanceSymbolCreateDto createDto) {
        BinanceSymbol binanceSymbol = new BinanceSymbol();
        BeanUtils.copyProperties(createDto, binanceSymbol);
        boolean success = binanceSymbolService.save(binanceSymbol);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除交易对信息表
     *
     * @param id 交易对信息表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除交易对信息表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "交易对信息表ID") Long id) {
        boolean success = binanceSymbolService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除交易对信息表
     *
     * @param ids 交易对信息表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除交易对信息表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "交易对信息表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceSymbolService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新交易对信息表信息
     *
     * @param updateDto 交易对信息表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新交易对信息表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "交易对信息表更新参数") BinanceSymbolUpdateDto updateDto) {

        BinanceSymbol binanceSymbol = new BinanceSymbol();
        BeanUtils.copyProperties(updateDto, binanceSymbol);
        boolean success = binanceSymbolService.updateById(binanceSymbol);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取交易对信息表列表
     *
     * @param queryDto 查询参数
     * @return 交易对信息表列表
     */
    @GetMapping
    @Operation(summary = "获取交易对信息表列表")
    public Result<List<BinanceSymbol>> list(@Parameter(description = "查询参数") BinanceSymbolQueryDto queryDto) {
        List<BinanceSymbol> list = binanceSymbolService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取交易对信息表详情
     *
     * @param id 交易对信息表ID
     * @return 交易对信息表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取交易对信息表详情")
    public Result<BinanceSymbol> getInfo(@PathVariable @Parameter(description = "交易对信息表ID") Long id) {
        BinanceSymbol entity = binanceSymbolService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询交易对信息表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询交易对信息表列表")
    public Result<Page<BinanceSymbol>> page(@Parameter(description = "分页信息") Page<BinanceSymbol> page, @Parameter(description = "查询参数") BinanceSymbolQueryDto queryDto) {
        Page<BinanceSymbol> pageResult = binanceSymbolService.page(page);
        return Result.success(pageResult);
    }

}
