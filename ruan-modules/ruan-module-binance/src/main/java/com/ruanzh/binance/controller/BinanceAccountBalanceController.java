package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceAccountBalance;
import com.ruanzh.binance.service.BinanceAccountBalanceService;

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
 * 账户余额表管理控制层。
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
     * 创建账户余额表。
     *
     * @param createDto 账户余额表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建账户余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "账户余额表创建参数") BinanceAccountBalanceCreateDto createDto) {
        BinanceAccountBalance binanceAccountBalance = new BinanceAccountBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, binanceAccountBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceAccountBalanceService.save(binanceAccountBalance);
    }

    /**
     * 删除账户余额表。
     *
     * @param id 账户余额表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除账户余额表")
    public boolean remove(@PathVariable @Parameter(description = "账户余额表ID") Long id) {
        return binanceAccountBalanceService.removeById(id);
    }

    /**
     * 更新账户余额表信息。
     *
     * @param updateDto 账户余额表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新账户余额表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "账户余额表更新参数") BinanceAccountBalanceUpdateDto updateDto) {

        BinanceAccountBalance binanceAccountBalance = new BinanceAccountBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, binanceAccountBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceAccountBalanceService.updateById(binanceAccountBalance);
    }

    /**
     * 获取账户余额表列表。
     *
     * @param queryDto 查询参数
     * @return 账户余额表列表
     */
    @GetMapping
    @Operation(summary = "获取账户余额表列表")
    public List<BinanceAccountBalance> list(@Parameter(description = "查询参数") BinanceAccountBalanceQueryDto queryDto) {
        return binanceAccountBalanceService.list();
    }

    /**
     * 根据ID获取账户余额表详情。
     *
     * @param id 账户余额表ID
     * @return 账户余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取账户余额表详情")
    public BinanceAccountBalance getInfo(@PathVariable @Parameter(description = "账户余额表ID") Long id) {
        return binanceAccountBalanceService.getById(id);
    }

    /**
     * 分页查询账户余额表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询账户余额表列表")
    public Page<BinanceAccountBalance> page(@Parameter(description = "分页信息") Page<BinanceAccountBalance> page, @Parameter(description = "查询参数") BinanceAccountBalanceQueryDto queryDto) {
        return binanceAccountBalanceService.page(page);
    }

}
