package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.AccountCR;
import com.ruanzh.sys.entity.dto.AccountUR;
import com.ruanzh.sys.service.SysAccountService;
import io.github.linpeilie.Converter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "用户表接口")
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class SysAccountController {

    private final SysAccountService sysAccountService;

    private final Converter converter;

    /**
     * 保存用户表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增用户表")
    public boolean add(@Valid @RequestBody @Parameter(description = "用户表") AccountCR cr) {
        SysAccount sysAccount = new SysAccount();
        BeanUtils.copyProperties(cr, new SysAccount());
        return sysAccountService.save(sysAccount);
    }

    /**
     * 根据主键删除用户表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除用户表")
    public boolean remove(@PathVariable @Parameter(description = "用户表主键") Long id) {
        return sysAccountService.removeById(id);
    }

    /**
     * 根据主键更新用户表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新用户表")
    public boolean update(@Valid @RequestBody @Parameter(description = "用户表") AccountUR ur) {

        return sysAccountService.updateById(converter.convert(ur, SysAccount.class));
    }

    /**
     * 查询所有用户表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有用户表")
    public List<SysAccount> list() {
        return sysAccountService.list();
    }

    /**
     * 根据主键获取用户表。
     *
     * @param id 用户表主键
     * @return 用户表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取用户表")
    public SysAccount getInfo(@PathVariable @Parameter(description = "用户表主键") Long id) {
        return sysAccountService.getById(id);
    }

    /**
     * 分页查询用户表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询用户表")
    public Page<SysAccount> page(@Parameter(description = "分页信息") Page<SysAccount> page) {
        return sysAccountService.page(page);
    }

}
