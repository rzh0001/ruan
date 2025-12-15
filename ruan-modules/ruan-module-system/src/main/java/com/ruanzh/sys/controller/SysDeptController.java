package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.service.SysDeptService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysDeptCR;
import com.ruanzh.sys.entity.dto.SysDeptUR;
import jakarta.validation.Valid;

/**
 * 部门表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "部门表接口")
@RequestMapping("/api/sysDept")
@RequiredArgsConstructor
public class SysDeptController {

    private final SysDeptService sysDeptService;

    /**
     * 保存部门表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增部门表")
    public boolean add(@Valid @RequestBody @Parameter(description = "部门表") SysDeptCR cr) {
        SysDept sysDept = new SysDept();
        BeanUtils.copyProperties(cr, sysDept);
        return sysDeptService.save(sysDept);
    }

    /**
     * 根据主键删除部门表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除部门表")
    public boolean remove(@PathVariable @Parameter(description = "部门表主键") Long id) {
        return sysDeptService.removeById(id);
    }

    /**
     * 根据主键更新部门表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新部门表")
    public boolean update(@Valid @RequestBody @Parameter(description = "部门表") SysDeptUR ur) {

        SysDept sysDept = new SysDept();
        BeanUtils.copyProperties(ur, sysDept);
        return sysDeptService.updateById(sysDept);
    }

    /**
     * 查询所有部门表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有部门表")
    public List<SysDept> list() {
        return sysDeptService.list();
    }

    /**
     * 根据主键获取部门表。
     *
     * @param id 部门表主键
     * @return 部门表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取部门表")
    public SysDept getInfo(@PathVariable @Parameter(description = "部门表主键") Long id) {
        return sysDeptService.getById(id);
    }

    /**
     * 分页查询部门表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询部门表")
    public Page<SysDept> page(@Parameter(description = "分页信息") Page<SysDept> page) {
        return sysDeptService.page(page);
    }

}
