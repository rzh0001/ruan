package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceFundingBalance;
import com.ruanzh.binance.service.BinanceFundingBalanceService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceFundingBalanceCreateDto;
import com.ruanzh.binance.entity.dto.BinanceFundingBalanceUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceFundingBalanceQueryDto;
import jakarta.validation.Valid;

/**
 * Binance资金账户余额表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "Binance资金账户余额表管理接口")
@RequestMapping("/api/binanceFundingBalance")
@RequiredArgsConstructor
public class BinanceFundingBalanceController {

    private final BinanceFundingBalanceService binanceFundingBalanceService;

    /**
     * 创建Binance资金账户余额表
     *
     * @param createDto Binance资金账户余额表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建Binance资金账户余额表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "Binance资金账户余额表创建参数") BinanceFundingBalanceCreateDto createDto) {
        BinanceFundingBalance binanceFundingBalance = new BinanceFundingBalance();
        BeanUtils.copyProperties(createDto, binanceFundingBalance);
        boolean success = binanceFundingBalanceService.save(binanceFundingBalance);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除Binance资金账户余额表
     *
     * @param id Binance资金账户余额表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除Binance资金账户余额表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "Binance资金账户余额表ID") Long id) {
        boolean success = binanceFundingBalanceService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除Binance资金账户余额表
     *
     * @param ids Binance资金账户余额表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除Binance资金账户余额表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "Binance资金账户余额表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceFundingBalanceService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新Binance资金账户余额表信息
     *
     * @param updateDto Binance资金账户余额表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新Binance资金账户余额表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "Binance资金账户余额表更新参数") BinanceFundingBalanceUpdateDto updateDto) {

        BinanceFundingBalance binanceFundingBalance = new BinanceFundingBalance();
        BeanUtils.copyProperties(updateDto, binanceFundingBalance);
        boolean success = binanceFundingBalanceService.updateById(binanceFundingBalance);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取Binance资金账户余额表列表
     *
     * @param queryDto 查询参数
     * @return Binance资金账户余额表列表
     */
    @GetMapping
    @Operation(summary = "获取Binance资金账户余额表列表")
    public Result<List<BinanceFundingBalance>> list(@Parameter(description = "查询参数") BinanceFundingBalanceQueryDto queryDto) {
        List<BinanceFundingBalance> list = binanceFundingBalanceService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取Binance资金账户余额表详情
     *
     * @param id Binance资金账户余额表ID
     * @return Binance资金账户余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取Binance资金账户余额表详情")
    public Result<BinanceFundingBalance> getInfo(@PathVariable @Parameter(description = "Binance资金账户余额表ID") Long id) {
        BinanceFundingBalance entity = binanceFundingBalanceService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询Binance资金账户余额表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询Binance资金账户余额表列表")
    public Result<Page<BinanceFundingBalance>> page(@Parameter(description = "分页信息") Page<BinanceFundingBalance> page, @Parameter(description = "查询参数") BinanceFundingBalanceQueryDto queryDto) {
        Page<BinanceFundingBalance> pageResult = binanceFundingBalanceService.page(page);
        return Result.success(pageResult);
    }

}
