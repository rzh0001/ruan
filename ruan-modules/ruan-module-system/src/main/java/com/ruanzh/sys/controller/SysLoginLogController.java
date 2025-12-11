package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.sys.entity.SysLoginLog;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.service.SysLoginLogService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import io.github.linpeilie.Converter;
import com.ruanzh.sys.entity.dto.LoginLogCR;
import com.ruanzh.sys.entity.dto.LoginLogUR;
import jakarta.validation.Valid;

/**
 * 登录日志表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "登录日志表接口")
@RequestMapping("/api/loginLog")
@RequiredArgsConstructor
public class SysLoginLogController {

    private final SysLoginLogService sysLoginLogService;

    private final Converter converter;

    /**
     * 保存登录日志表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增登录日志表")
    public boolean add(@Valid @RequestBody @Parameter(description = "登录日志表") LoginLogCR cr) {
        return sysLoginLogService.save(converter.convert(cr, SysLoginLog.class));
    }

    /**
     * 根据主键删除登录日志表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除登录日志表")
    public boolean remove(@PathVariable @Parameter(description = "登录日志表主键") Long id) {
        return sysLoginLogService.removeById(id);
    }

    /**
     * 根据主键更新登录日志表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新登录日志表")
    public boolean update(@Valid @RequestBody @Parameter(description = "登录日志表") LoginLogUR ur) {

        return sysLoginLogService.updateById(converter.convert(ur, SysLoginLog.class));
    }

    /**
     * 查询所有登录日志表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有登录日志表")
    public List<SysLoginLog> list() {
        return sysLoginLogService.list();
    }

    /**
     * 根据主键获取登录日志表。
     *
     * @param id 登录日志表主键
     * @return 登录日志表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取登录日志表")
    public SysLoginLog getInfo(@PathVariable @Parameter(description = "登录日志表主键") Long id) {
        return sysLoginLogService.getById(id);
    }

    /**
     * 分页查询登录日志表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询登录日志表")
    public Page<SysLoginLog> page(@Parameter(description = "分页信息") Page<SysLoginLog> page) {
        return sysLoginLogService.page(page);
    }

}
