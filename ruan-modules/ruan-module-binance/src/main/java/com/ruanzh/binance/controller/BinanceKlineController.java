package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceKline;
import com.ruanzh.binance.service.BinanceKlineService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceKlineCreateDto;
import com.ruanzh.binance.entity.dto.BinanceKlineUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceKlineQueryDto;
import jakarta.validation.Valid;

/**
 * K线数据表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "K线数据表管理接口")
@RequestMapping("/api/binanceKline")
@RequiredArgsConstructor
public class BinanceKlineController {

    private final BinanceKlineService binanceKlineService;

    /**
     * 创建K线数据表
     *
     * @param createDto K线数据表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建K线数据表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "K线数据表创建参数") BinanceKlineCreateDto createDto) {
        BinanceKline binanceKline = new BinanceKline();
        BeanUtils.copyProperties(createDto, binanceKline);
        boolean success = binanceKlineService.save(binanceKline);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除K线数据表
     *
     * @param id K线数据表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除K线数据表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "K线数据表ID") Long id) {
        boolean success = binanceKlineService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除K线数据表
     *
     * @param ids K线数据表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除K线数据表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "K线数据表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceKlineService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新K线数据表信息
     *
     * @param updateDto K线数据表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新K线数据表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "K线数据表更新参数") BinanceKlineUpdateDto updateDto) {

        BinanceKline binanceKline = new BinanceKline();
        BeanUtils.copyProperties(updateDto, binanceKline);
        boolean success = binanceKlineService.updateById(binanceKline);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取K线数据表列表
     *
     * @param queryDto 查询参数
     * @return K线数据表列表
     */
    @GetMapping
    @Operation(summary = "获取K线数据表列表")
    public Result<List<BinanceKline>> list(@Parameter(description = "查询参数") BinanceKlineQueryDto queryDto) {
        List<BinanceKline> list = binanceKlineService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取K线数据表详情
     *
     * @param id K线数据表ID
     * @return K线数据表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取K线数据表详情")
    public Result<BinanceKline> getInfo(@PathVariable @Parameter(description = "K线数据表ID") Long id) {
        BinanceKline entity = binanceKlineService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询K线数据表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询K线数据表列表")
    public Result<Page<BinanceKline>> page(@Parameter(description = "分页信息") Page<BinanceKline> page, @Parameter(description = "查询参数") BinanceKlineQueryDto queryDto) {
        Page<BinanceKline> pageResult = binanceKlineService.page(page);
        return Result.success(pageResult);
    }

}
