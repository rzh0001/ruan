package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceTrade;
import com.ruanzh.binance.service.BinanceTradeService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceTradeCreateDto;
import com.ruanzh.binance.entity.dto.BinanceTradeUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceTradeQueryDto;
import jakarta.validation.Valid;

/**
 * 成交记录表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "成交记录表管理接口")
@RequestMapping("/api/binanceTrade")
@RequiredArgsConstructor
public class BinanceTradeController {

    private final BinanceTradeService binanceTradeService;

    /**
     * 创建成交记录表
     *
     * @param createDto 成交记录表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建成交记录表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "成交记录表创建参数") BinanceTradeCreateDto createDto) {
        BinanceTrade binanceTrade = new BinanceTrade();
        BeanUtils.copyProperties(createDto, binanceTrade);
        boolean success = binanceTradeService.save(binanceTrade);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除成交记录表
     *
     * @param id 成交记录表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除成交记录表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "成交记录表ID") Long id) {
        boolean success = binanceTradeService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除成交记录表
     *
     * @param ids 成交记录表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除成交记录表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "成交记录表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceTradeService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新成交记录表信息
     *
     * @param updateDto 成交记录表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新成交记录表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "成交记录表更新参数") BinanceTradeUpdateDto updateDto) {

        BinanceTrade binanceTrade = new BinanceTrade();
        BeanUtils.copyProperties(updateDto, binanceTrade);
        boolean success = binanceTradeService.updateById(binanceTrade);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取成交记录表列表
     *
     * @param queryDto 查询参数
     * @return 成交记录表列表
     */
    @GetMapping
    @Operation(summary = "获取成交记录表列表")
    public Result<List<BinanceTrade>> list(@Parameter(description = "查询参数") BinanceTradeQueryDto queryDto) {
        List<BinanceTrade> list = binanceTradeService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取成交记录表详情
     *
     * @param id 成交记录表ID
     * @return 成交记录表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取成交记录表详情")
    public Result<BinanceTrade> getInfo(@PathVariable @Parameter(description = "成交记录表ID") Long id) {
        BinanceTrade entity = binanceTradeService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询成交记录表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询成交记录表列表")
    public Result<Page<BinanceTrade>> page(@Parameter(description = "分页信息") Page<BinanceTrade> page, @Parameter(description = "查询参数") BinanceTradeQueryDto queryDto) {
        Page<BinanceTrade> pageResult = binanceTradeService.page(page);
        return Result.success(pageResult);
    }

}
