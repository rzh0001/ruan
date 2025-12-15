package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.service.SysPositionService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysPositionCR;
import com.ruanzh.sys.entity.dto.SysPositionUR;
import jakarta.validation.Valid;

/**
 * 职位表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "职位表接口")
@RequestMapping("/api/sysPosition")
@RequiredArgsConstructor
public class SysPositionController {

    private final SysPositionService sysPositionService;

    /**
     * 保存职位表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增职位表")
    public boolean add(@Valid @RequestBody @Parameter(description = "职位表") SysPositionCR cr) {
        SysPosition sysPosition = new SysPosition();
        BeanUtils.copyProperties(cr, sysPosition);
        return sysPositionService.save(sysPosition);
    }

    /**
     * 根据主键删除职位表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除职位表")
    public boolean remove(@PathVariable @Parameter(description = "职位表主键") Long id) {
        return sysPositionService.removeById(id);
    }

    /**
     * 根据主键更新职位表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新职位表")
    public boolean update(@Valid @RequestBody @Parameter(description = "职位表") SysPositionUR ur) {

        SysPosition sysPosition = new SysPosition();
        BeanUtils.copyProperties(ur, sysPosition);
        return sysPositionService.updateById(sysPosition);
    }

    /**
     * 查询所有职位表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有职位表")
    public List<SysPosition> list() {
        return sysPositionService.list();
    }

    /**
     * 根据主键获取职位表。
     *
     * @param id 职位表主键
     * @return 职位表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取职位表")
    public SysPosition getInfo(@PathVariable @Parameter(description = "职位表主键") Long id) {
        return sysPositionService.getById(id);
    }

    /**
     * 分页查询职位表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询职位表")
    public Page<SysPosition> page(@Parameter(description = "分页信息") Page<SysPosition> page) {
        return sysPositionService.page(page);
    }

}
