package com.ruanzh.binance.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.binance.entity.BinanceEarnBalance;
import com.ruanzh.binance.service.BinanceEarnBalanceService;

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
 * 理财余额表管理控制层。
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
     * 创建理财余额表。
     *
     * @param createDto 理财余额表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建理财余额表")
    public boolean add(@Valid @RequestBody @Parameter(description = "理财余额表创建参数") BinanceEarnBalanceCreateDto createDto) {
        BinanceEarnBalance binanceEarnBalance = new BinanceEarnBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, binanceEarnBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceEarnBalanceService.save(binanceEarnBalance);
    }

    /**
     * 删除理财余额表。
     *
     * @param id 理财余额表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除理财余额表")
    public boolean remove(@PathVariable @Parameter(description = "理财余额表ID") Long id) {
        return binanceEarnBalanceService.removeById(id);
    }

    /**
     * 更新理财余额表信息。
     *
     * @param updateDto 理财余额表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新理财余额表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "理财余额表更新参数") BinanceEarnBalanceUpdateDto updateDto) {

        BinanceEarnBalance binanceEarnBalance = new BinanceEarnBalance();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, binanceEarnBalance); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return binanceEarnBalanceService.updateById(binanceEarnBalance);
    }

    /**
     * 获取理财余额表列表。
     *
     * @param queryDto 查询参数
     * @return 理财余额表列表
     */
    @GetMapping
    @Operation(summary = "获取理财余额表列表")
    public List<BinanceEarnBalance> list(@Parameter(description = "查询参数") BinanceEarnBalanceQueryDto queryDto) {
        return binanceEarnBalanceService.list();
    }

    /**
     * 根据ID获取理财余额表详情。
     *
     * @param id 理财余额表ID
     * @return 理财余额表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取理财余额表详情")
    public BinanceEarnBalance getInfo(@PathVariable @Parameter(description = "理财余额表ID") Long id) {
        return binanceEarnBalanceService.getById(id);
    }

    /**
     * 分页查询理财余额表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询理财余额表列表")
    public Page<BinanceEarnBalance> page(@Parameter(description = "分页信息") Page<BinanceEarnBalance> page, @Parameter(description = "查询参数") BinanceEarnBalanceQueryDto queryDto) {
        return binanceEarnBalanceService.page(page);
    }

}
