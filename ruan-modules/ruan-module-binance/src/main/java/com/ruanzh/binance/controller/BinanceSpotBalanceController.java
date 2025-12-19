package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceSpotBalance;
import com.ruanzh.binance.service.BinanceSpotBalanceService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceSpotBalanceCreateDto;
import com.ruanzh.binance.entity.dto.BinanceSpotBalanceUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceSpotBalanceQueryDto;
import jakarta.validation.Valid;

/**
 * 现货余额表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "现货余额表管理接口")
@RequestMapping("/api/binanceSpotBalance")
@RequiredArgsConstructor
public class BinanceSpotBalanceController {

    private final BinanceSpotBalanceService binanceSpotBalanceService;

    /**
     * 创建现货余额表
     *
     * @param createDto 现货余额表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建现货余额表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "现货余额表创建参数") BinanceSpotBalanceCreateDto createDto) {
        BinanceSpotBalance binanceSpotBalance = new BinanceSpotBalance();
        BeanUtils.copyProperties(createDto, binanceSpotBalance);
        boolean success = binanceSpotBalanceService.save(binanceSpotBalance);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除现货余额表
     *
     * @param id 现货余额表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除现货余额表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "现货余额表ID") Long id) {
        boolean success = binanceSpotBalanceService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除现货余额表
     *
     * @param ids 现货余额表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除现货余额表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "现货余额表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceSpotBalanceService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新现货余额表信息
     *
     * @param updateDto 现货余额表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新现货余额表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "现货余额表更新参数") BinanceSpotBalanceUpdateDto updateDto) {

        BinanceSpotBalance binanceSpotBalance = new BinanceSpotBalance();
        BeanUtils.copyProperties(updateDto, binanceSpotBalance);
        boolean success = binanceSpotBalanceService.updateById(binanceSpotBalance);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取现货余额表列表
     *
     * @param queryDto 查询参数
     * @return 现货余额表列表
     */
    @GetMapping
    @Operation(summary = "获取现货余额表列表")
    public Result<List<BinanceSpotBalance>> list(@Parameter(description = "查询参数") BinanceSpotBalanceQueryDto queryDto) {
        List<BinanceSpotBalance> list = binanceSpotBalanceService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取现货余额表详情
     *
     * @param id 现货余额表ID
     * @return 现货余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取现货余额表详情")
    public Result<BinanceSpotBalance> getInfo(@PathVariable @Parameter(description = "现货余额表ID") Long id) {
        BinanceSpotBalance entity = binanceSpotBalanceService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询现货余额表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询现货余额表列表")
    public Result<Page<BinanceSpotBalance>> page(@Parameter(description = "分页信息") Page<BinanceSpotBalance> page, @Parameter(description = "查询参数") BinanceSpotBalanceQueryDto queryDto) {
        Page<BinanceSpotBalance> pageResult = binanceSpotBalanceService.page(page);
        return Result.success(pageResult);
    }

}
