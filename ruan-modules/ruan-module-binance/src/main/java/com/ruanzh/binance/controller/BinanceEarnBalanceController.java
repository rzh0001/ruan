package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceEarnBalance;
import com.ruanzh.binance.service.BinanceEarnBalanceService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceEarnBalanceCreateDto;
import com.ruanzh.binance.entity.dto.BinanceEarnBalanceUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceEarnBalanceQueryDto;
import jakarta.validation.Valid;

/**
 * 理财余额表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "理财余额表管理接口")
@RequestMapping("/api/binanceEarnBalance")
@RequiredArgsConstructor
public class BinanceEarnBalanceController {

    private final BinanceEarnBalanceService binanceEarnBalanceService;

    /**
     * 创建理财余额表
     *
     * @param createDto 理财余额表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建理财余额表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "理财余额表创建参数") BinanceEarnBalanceCreateDto createDto) {
        BinanceEarnBalance binanceEarnBalance = new BinanceEarnBalance();
        BeanUtils.copyProperties(createDto, binanceEarnBalance);
        boolean success = binanceEarnBalanceService.save(binanceEarnBalance);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除理财余额表
     *
     * @param id 理财余额表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除理财余额表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "理财余额表ID") Long id) {
        boolean success = binanceEarnBalanceService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除理财余额表
     *
     * @param ids 理财余额表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除理财余额表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "理财余额表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceEarnBalanceService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新理财余额表信息
     *
     * @param updateDto 理财余额表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新理财余额表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "理财余额表更新参数") BinanceEarnBalanceUpdateDto updateDto) {

        BinanceEarnBalance binanceEarnBalance = new BinanceEarnBalance();
        BeanUtils.copyProperties(updateDto, binanceEarnBalance);
        boolean success = binanceEarnBalanceService.updateById(binanceEarnBalance);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取理财余额表列表
     *
     * @param queryDto 查询参数
     * @return 理财余额表列表
     */
    @GetMapping
    @Operation(summary = "获取理财余额表列表")
    public Result<List<BinanceEarnBalance>> list(@Parameter(description = "查询参数") BinanceEarnBalanceQueryDto queryDto) {
        List<BinanceEarnBalance> list = binanceEarnBalanceService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取理财余额表详情
     *
     * @param id 理财余额表ID
     * @return 理财余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取理财余额表详情")
    public Result<BinanceEarnBalance> getInfo(@PathVariable @Parameter(description = "理财余额表ID") Long id) {
        BinanceEarnBalance entity = binanceEarnBalanceService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询理财余额表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询理财余额表列表")
    public Result<Page<BinanceEarnBalance>> page(@Parameter(description = "分页信息") Page<BinanceEarnBalance> page, @Parameter(description = "查询参数") BinanceEarnBalanceQueryDto queryDto) {
        Page<BinanceEarnBalance> pageResult = binanceEarnBalanceService.page(page);
        return Result.success(pageResult);
    }

}
