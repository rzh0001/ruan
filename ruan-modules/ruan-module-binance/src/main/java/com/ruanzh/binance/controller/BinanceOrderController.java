package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceOrder;
import com.ruanzh.binance.service.BinanceOrderService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceOrderCreateDto;
import com.ruanzh.binance.entity.dto.BinanceOrderUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceOrderQueryDto;
import jakarta.validation.Valid;

/**
 * 订单表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "订单表管理接口")
@RequestMapping("/api/binanceOrder")
@RequiredArgsConstructor
public class BinanceOrderController {

    private final BinanceOrderService binanceOrderService;

    /**
     * 创建订单表
     *
     * @param createDto 订单表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建订单表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "订单表创建参数") BinanceOrderCreateDto createDto) {
        BinanceOrder binanceOrder = new BinanceOrder();
        BeanUtils.copyProperties(createDto, binanceOrder);
        boolean success = binanceOrderService.save(binanceOrder);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除订单表
     *
     * @param id 订单表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除订单表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "订单表ID") Long id) {
        boolean success = binanceOrderService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除订单表
     *
     * @param ids 订单表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除订单表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "订单表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceOrderService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新订单表信息
     *
     * @param updateDto 订单表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新订单表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "订单表更新参数") BinanceOrderUpdateDto updateDto) {

        BinanceOrder binanceOrder = new BinanceOrder();
        BeanUtils.copyProperties(updateDto, binanceOrder);
        boolean success = binanceOrderService.updateById(binanceOrder);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取订单表列表
     *
     * @param queryDto 查询参数
     * @return 订单表列表
     */
    @GetMapping
    @Operation(summary = "获取订单表列表")
    public Result<List<BinanceOrder>> list(@Parameter(description = "查询参数") BinanceOrderQueryDto queryDto) {
        List<BinanceOrder> list = binanceOrderService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取订单表详情
     *
     * @param id 订单表ID
     * @return 订单表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取订单表详情")
    public Result<BinanceOrder> getInfo(@PathVariable @Parameter(description = "订单表ID") Long id) {
        BinanceOrder entity = binanceOrderService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询订单表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询订单表列表")
    public Result<Page<BinanceOrder>> page(@Parameter(description = "分页信息") Page<BinanceOrder> page, @Parameter(description = "查询参数") BinanceOrderQueryDto queryDto) {
        Page<BinanceOrder> pageResult = binanceOrderService.page(page);
        return Result.success(pageResult);
    }

}
