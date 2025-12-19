package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceFuturesBalance;
import com.ruanzh.binance.service.BinanceFuturesBalanceService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceFuturesBalanceCreateDto;
import com.ruanzh.binance.entity.dto.BinanceFuturesBalanceUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceFuturesBalanceQueryDto;
import jakarta.validation.Valid;

/**
 * 合约余额表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "合约余额表管理接口")
@RequestMapping("/api/binanceFuturesBalance")
@RequiredArgsConstructor
public class BinanceFuturesBalanceController {

    private final BinanceFuturesBalanceService binanceFuturesBalanceService;

    /**
     * 创建合约余额表
     *
     * @param createDto 合约余额表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建合约余额表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "合约余额表创建参数") BinanceFuturesBalanceCreateDto createDto) {
        BinanceFuturesBalance binanceFuturesBalance = new BinanceFuturesBalance();
        BeanUtils.copyProperties(createDto, binanceFuturesBalance);
        boolean success = binanceFuturesBalanceService.save(binanceFuturesBalance);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除合约余额表
     *
     * @param id 合约余额表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除合约余额表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "合约余额表ID") Long id) {
        boolean success = binanceFuturesBalanceService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除合约余额表
     *
     * @param ids 合约余额表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除合约余额表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "合约余额表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceFuturesBalanceService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新合约余额表信息
     *
     * @param updateDto 合约余额表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新合约余额表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "合约余额表更新参数") BinanceFuturesBalanceUpdateDto updateDto) {

        BinanceFuturesBalance binanceFuturesBalance = new BinanceFuturesBalance();
        BeanUtils.copyProperties(updateDto, binanceFuturesBalance);
        boolean success = binanceFuturesBalanceService.updateById(binanceFuturesBalance);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取合约余额表列表
     *
     * @param queryDto 查询参数
     * @return 合约余额表列表
     */
    @GetMapping
    @Operation(summary = "获取合约余额表列表")
    public Result<List<BinanceFuturesBalance>> list(@Parameter(description = "查询参数") BinanceFuturesBalanceQueryDto queryDto) {
        List<BinanceFuturesBalance> list = binanceFuturesBalanceService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取合约余额表详情
     *
     * @param id 合约余额表ID
     * @return 合约余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取合约余额表详情")
    public Result<BinanceFuturesBalance> getInfo(@PathVariable @Parameter(description = "合约余额表ID") Long id) {
        BinanceFuturesBalance entity = binanceFuturesBalanceService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询合约余额表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询合约余额表列表")
    public Result<Page<BinanceFuturesBalance>> page(@Parameter(description = "分页信息") Page<BinanceFuturesBalance> page, @Parameter(description = "查询参数") BinanceFuturesBalanceQueryDto queryDto) {
        Page<BinanceFuturesBalance> pageResult = binanceFuturesBalanceService.page(page);
        return Result.success(pageResult);
    }

}
