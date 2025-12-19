package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceMarginBalance;
import com.ruanzh.binance.service.BinanceMarginBalanceService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceMarginBalanceCreateDto;
import com.ruanzh.binance.entity.dto.BinanceMarginBalanceUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceMarginBalanceQueryDto;
import jakarta.validation.Valid;

/**
 * 杠杆余额表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "杠杆余额表管理接口")
@RequestMapping("/api/binanceMarginBalance")
@RequiredArgsConstructor
public class BinanceMarginBalanceController {

    private final BinanceMarginBalanceService binanceMarginBalanceService;

    /**
     * 创建杠杆余额表
     *
     * @param createDto 杠杆余额表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建杠杆余额表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "杠杆余额表创建参数") BinanceMarginBalanceCreateDto createDto) {
        BinanceMarginBalance binanceMarginBalance = new BinanceMarginBalance();
        BeanUtils.copyProperties(createDto, binanceMarginBalance);
        boolean success = binanceMarginBalanceService.save(binanceMarginBalance);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除杠杆余额表
     *
     * @param id 杠杆余额表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除杠杆余额表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "杠杆余额表ID") Long id) {
        boolean success = binanceMarginBalanceService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除杠杆余额表
     *
     * @param ids 杠杆余额表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除杠杆余额表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "杠杆余额表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceMarginBalanceService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新杠杆余额表信息
     *
     * @param updateDto 杠杆余额表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新杠杆余额表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "杠杆余额表更新参数") BinanceMarginBalanceUpdateDto updateDto) {

        BinanceMarginBalance binanceMarginBalance = new BinanceMarginBalance();
        BeanUtils.copyProperties(updateDto, binanceMarginBalance);
        boolean success = binanceMarginBalanceService.updateById(binanceMarginBalance);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取杠杆余额表列表
     *
     * @param queryDto 查询参数
     * @return 杠杆余额表列表
     */
    @GetMapping
    @Operation(summary = "获取杠杆余额表列表")
    public Result<List<BinanceMarginBalance>> list(@Parameter(description = "查询参数") BinanceMarginBalanceQueryDto queryDto) {
        List<BinanceMarginBalance> list = binanceMarginBalanceService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取杠杆余额表详情
     *
     * @param id 杠杆余额表ID
     * @return 杠杆余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取杠杆余额表详情")
    public Result<BinanceMarginBalance> getInfo(@PathVariable @Parameter(description = "杠杆余额表ID") Long id) {
        BinanceMarginBalance entity = binanceMarginBalanceService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询杠杆余额表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询杠杆余额表列表")
    public Result<Page<BinanceMarginBalance>> page(@Parameter(description = "分页信息") Page<BinanceMarginBalance> page, @Parameter(description = "查询参数") BinanceMarginBalanceQueryDto queryDto) {
        Page<BinanceMarginBalance> pageResult = binanceMarginBalanceService.page(page);
        return Result.success(pageResult);
    }

}
