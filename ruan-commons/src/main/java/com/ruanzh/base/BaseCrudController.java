package com.ruanzh.base;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.io.Serializable;
import java.util.List;

/**
 * 通用 CRUD 控制器基类
 * <p>
 * 提供标准的 RESTful CRUD 端点模板，子类继承后自动获得以下能力：
 * <ul>
 *   <li>POST /        — 创建实体</li>
 *   <li>DELETE /{id}  — 删除实体</li>
 *   <li>DELETE /batch — 批量删除</li>
 *   <li>PUT /         — 更新实体</li>
 *   <li>GET /page     — 分页查询</li>
 *   <li>GET /{id}     — 查看详情</li>
 *   <li>GET /list     — 列表查询（不分页）</li>
 *   <li>GET /export   — 导出数据</li>
 *   <li>GET /count    — 统计数量</li>
 * </ul>
 * <p>
 * 子类只需：{@code extends BaseCrudController&lt;Entity, Service&gt;} +
 * 提供 {@code @RequestMapping} 和 {@code @RequiredArgsConstructor}。
 * 当需要 DTO 特殊转换时，重写对应的方法。
 *
 * @param <T>  实体类型
 * @param <S>  服务类型（需实现 BaseService 接口）
 * @param <ID> 主键类型
 * @author ruanzh
 * @since 1.0
 */
public abstract class BaseCrudController<T, ID extends Serializable, S extends BaseService<T>> extends BaseController {

    protected final S service;

    public BaseCrudController(S service) {
        this.service = service;
    }

    // ========== 可重写的钩子方法 ==========

    /**
     * 创建实体前的 DTO 转换钩子。
     * 默认直接返回 {@code entity}，子类可重写以接收 DTO 并转换为实体。
     */
    protected T beforeCreate(T entity) {
        return entity;
    }

    /**
     * 更新实体前的 DTO 转换钩子。
     * 默认直接返回 {@code entity}，子类可重写以接收 DTO 合并到已有实体。
     */
    protected T beforeUpdate(T entity) {
        return entity;
    }

    // ========== 标准 CRUD 端点 ==========

    @PostMapping
    @Operation(summary = "创建")
    public Result<T> create(@Valid @RequestBody T entity) {
        T converted = beforeCreate(entity);
        T result = service.createEntity(converted);
        return success(result);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除")
    public Result<Boolean> remove(@PathVariable ID id) {
        boolean success = service.deleteEntity(id);
        return success(success);
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除")
    public Result<Boolean> removeBatch(@RequestBody List<ID> ids) {
        boolean success = service.batchDeleteEntity(ids);
        return success(success);
    }

    @PutMapping
    @Operation(summary = "更新")
    public Result<T> update(@Valid @RequestBody T entity) {
        T converted = beforeUpdate(entity);
        T result = service.updateEntity(converted);
        return success(result);
    }

    @GetMapping("/page")
    @Operation(summary = "分页查询")
    public Result<Page<T>> page(@Valid T queryDto) {
        // 子类若使用 DTO 查询需重写本方法
        return success(service.pageWithQuery(new Page<>(1, 10), queryDto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取详情")
    public Result<T> getInfo(@PathVariable ID id) {
        T entity = service.getEntityById(id);
        return success(entity);
    }

    @GetMapping("/list")
    @Operation(summary = "获取列表（不分页）")
    public Result<List<T>> list(@Valid T queryDto) {
        List<T> list = service.listWithQuery(queryDto);
        return success(list);
    }

    @GetMapping("/export")
    @Operation(summary = "导出数据")
    @cn.dev33.satoken.annotation.SaCheckPermission("entity:export")
    public Result<List<T>> export(@Valid T queryDto) {
        List<T> data = service.exportData(queryDto);
        return success(data);
    }

    @GetMapping("/count")
    @Operation(summary = "统计数量")
    @cn.dev33.satoken.annotation.SaCheckPermission("entity:count")
    public Result<Long> count(@Valid T queryDto) {
        long count = service.countWithQuery(queryDto);
        return success(count);
    }
}
