package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceAccount;
import com.ruanzh.binance.service.BinanceAccountService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.binance.entity.dto.BinanceAccountCreateDto;
import com.ruanzh.binance.entity.dto.BinanceAccountUpdateDto;
import com.ruanzh.binance.entity.dto.BinanceAccountQueryDto;
import jakarta.validation.Valid;

/**
 * Binance账户表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "Binance账户表管理接口")
@RequestMapping("/api/binanceAccount")
@RequiredArgsConstructor
public class BinanceAccountController {

    private final BinanceAccountService binanceAccountService;

    /**
     * 创建Binance账户表
     *
     * @param createDto Binance账户表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建Binance账户表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "Binance账户表创建参数") BinanceAccountCreateDto createDto) {
        BinanceAccount binanceAccount = new BinanceAccount();
        BeanUtils.copyProperties(createDto, binanceAccount);
        boolean success = binanceAccountService.save(binanceAccount);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除Binance账户表
     *
     * @param id Binance账户表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除Binance账户表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "Binance账户表ID") Long id) {
        boolean success = binanceAccountService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除Binance账户表
     *
     * @param ids Binance账户表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除Binance账户表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "Binance账户表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = binanceAccountService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新Binance账户表信息
     *
     * @param updateDto Binance账户表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新Binance账户表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "Binance账户表更新参数") BinanceAccountUpdateDto updateDto) {

        BinanceAccount binanceAccount = new BinanceAccount();
        BeanUtils.copyProperties(updateDto, binanceAccount);
        boolean success = binanceAccountService.updateById(binanceAccount);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取Binance账户表列表
     *
     * @param queryDto 查询参数
     * @return Binance账户表列表
     */
    @GetMapping
    @Operation(summary = "获取Binance账户表列表")
    public Result<List<BinanceAccount>> list(@Parameter(description = "查询参数") BinanceAccountQueryDto queryDto) {
        List<BinanceAccount> list = binanceAccountService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取Binance账户表详情
     *
     * @param id Binance账户表ID
     * @return Binance账户表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取Binance账户表详情")
    public Result<BinanceAccount> getInfo(@PathVariable @Parameter(description = "Binance账户表ID") Long id) {
        BinanceAccount entity = binanceAccountService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询Binance账户表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询Binance账户表列表")
    public Result<Page<BinanceAccount>> page(@Parameter(description = "分页信息") Page<BinanceAccount> page, @Parameter(description = "查询参数") BinanceAccountQueryDto queryDto) {
        Page<BinanceAccount> pageResult = binanceAccountService.page(page);
        return Result.success(pageResult);
    }

}
