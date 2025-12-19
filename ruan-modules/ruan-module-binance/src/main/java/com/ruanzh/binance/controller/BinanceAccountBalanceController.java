package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceAccountBalance;
import com.ruanzh.binance.service.BinanceAccountBalanceService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceAccountBalanceCreateDto;
import com.ruanzh.binance.entity.dto.BinanceAccountBalanceUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceAccountBalanceQueryDto;
import jakarta.validation.Valid;

/**
 * 账户余额表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "账户余额表管理接口")
@RequestMapping("/api/binanceAccountBalance")
@RequiredArgsConstructor
public class BinanceAccountBalanceController {

    private final BinanceAccountBalanceService binanceAccountBalanceService;

    /**
     * 创建账户余额表
     *
     * @param createDto 账户余额表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建账户余额表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "账户余额表创建参数") BinanceAccountBalanceCreateDto createDto) {
        BinanceAccountBalance binanceAccountBalance = new BinanceAccountBalance();
        BeanUtils.copyProperties(createDto, binanceAccountBalance);
        boolean success = binanceAccountBalanceService.save(binanceAccountBalance);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除账户余额表
     *
     * @param id 账户余额表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除账户余额表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "账户余额表ID") Long id) {
        boolean success = binanceAccountBalanceService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除账户余额表
     *
     * @param ids 账户余额表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除账户余额表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "账户余额表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceAccountBalanceService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新账户余额表信息
     *
     * @param updateDto 账户余额表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新账户余额表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "账户余额表更新参数") BinanceAccountBalanceUpdateDto updateDto) {

        BinanceAccountBalance binanceAccountBalance = new BinanceAccountBalance();
        BeanUtils.copyProperties(updateDto, binanceAccountBalance);
        boolean success = binanceAccountBalanceService.updateById(binanceAccountBalance);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取账户余额表列表
     *
     * @param queryDto 查询参数
     * @return 账户余额表列表
     */
    @GetMapping
    @Operation(summary = "获取账户余额表列表")
    public Result<List<BinanceAccountBalance>> list(@Parameter(description = "查询参数") BinanceAccountBalanceQueryDto queryDto) {
        List<BinanceAccountBalance> list = binanceAccountBalanceService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取账户余额表详情
     *
     * @param id 账户余额表ID
     * @return 账户余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取账户余额表详情")
    public Result<BinanceAccountBalance> getInfo(@PathVariable @Parameter(description = "账户余额表ID") Long id) {
        BinanceAccountBalance entity = binanceAccountBalanceService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询账户余额表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询账户余额表列表")
    public Result<Page<BinanceAccountBalance>> page(@Parameter(description = "分页信息") Page<BinanceAccountBalance> page, @Parameter(description = "查询参数") BinanceAccountBalanceQueryDto queryDto) {
        Page<BinanceAccountBalance> pageResult = binanceAccountBalanceService.page(page);
        return Result.success(pageResult);
    }

}
