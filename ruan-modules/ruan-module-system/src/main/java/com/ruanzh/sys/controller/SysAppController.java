package com.ruanzh.sys.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.mybatisflex.core.paginate.Page;
import com.ruanzh.base.BaseController;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.entity.dto.SysAppCreateDto;
import com.ruanzh.sys.entity.dto.SysAppQueryDto;
import com.ruanzh.sys.entity.dto.SysAppUpdateDto;
import com.ruanzh.sys.entity.vo.SysAppVO;
import com.ruanzh.sys.service.SysAppService;
import com.ruanzh.sys.service.biz.SysAppBizService;
import com.ruanzh.sys.service.biz.SysVoConverter;
import com.ruanzh.util.ExcelExportUtil;
import com.ruanzh.util.PageUtils;
import com.ruanzh.web.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 应用元数据管理控制层。
 *
 * <p>{@code GET /api/system/apps} 提供全部启用应用（不做权限过滤）；
 * 其余 CRUD 接口使用 {@code system:app:*} 权限码。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "应用管理接口")
@RequestMapping("/api/system/apps")
@RequiredArgsConstructor
public class SysAppController extends BaseController {

    private final SysAppService sysAppService;
    private final SysAppBizService sysAppBizService;
    private final SysVoConverter sysVoConverter;

    /**
     * 查询全部启用应用（不按权限过滤；无权限进入由前端 RoutePermissionGuard 显示未授权页面）。
     */
    @GetMapping
    @Operation(summary = "获取全部启用应用")
    public List<SysAppVO> listEnabledApps() {
        return sysVoConverter.toAppVOList(sysAppBizService.listAllEnabledApps());
    }

    /**
     * 创建应用。
     */
    @PostMapping
    @Operation(summary = "创建应用")
    @SaCheckPermission("system:app:create")
    public SysAppVO create(@Valid @RequestBody SysAppCreateDto createDto) {
        SysApp entity = sysAppService.createEntity(createDto.toEntity());
        return sysVoConverter.toAppVO(entity);
    }

    /**
     * 删除应用。
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除应用")
    @SaCheckPermission("system:app:delete")
    public boolean remove(@PathVariable UUID id) {
        return sysAppService.deleteEntity(id);
    }

    /**
     * 批量删除应用。
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除应用")
    @SaCheckPermission("system:app:delete")
    public boolean removeBatch(@RequestBody List<UUID> ids) {
        return sysAppService.batchDeleteEntity(ids);
    }

    /**
     * 更新应用。
     */
    @PutMapping
    @Operation(summary = "更新应用")
    @SaCheckPermission("system:app:update")
    public SysAppVO update(@Valid @RequestBody SysAppUpdateDto updateDto) {
        SysApp existing = sysAppService.getById(updateDto.id());
        if (existing == null) {
            throw new BusinessException("应用不存在");
        }
        SysApp entity = sysAppService.updateEntity(updateDto.toEntity(existing));
        return sysVoConverter.toAppVO(entity);
    }

    /**
     * 分页查询应用。
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询应用")
    @SaCheckPermission("system:app:view")
    public Page<SysAppVO> page(@Parameter(description = "查询参数") SysAppQueryDto queryDto) {
        Page<SysApp> page = PageUtils.of(queryDto.pageNum(), queryDto.pageSize());
        Page<SysApp> result = sysAppService.pageWithQuery(page, queryDto);
        return sysVoConverter.toAppVOPage(result);
    }

    /**
     * 应用详情。
     */
    @GetMapping("/{id}")
    @Operation(summary = "查询应用详情")
    @SaCheckPermission("system:app:view")
    public SysAppVO getInfo(@PathVariable UUID id) {
        return sysVoConverter.toAppVO(sysAppService.getEntityById(id));
    }

    /**
     * 应用列表（管理端）。
     */
    @GetMapping("/list")
    @Operation(summary = "查询应用列表")
    @SaCheckPermission("system:app:view")
    public List<SysAppVO> list(@Parameter(description = "查询参数") SysAppQueryDto queryDto) {
        return sysVoConverter.toAppVOList(sysAppService.listWithQuery(queryDto));
    }

    /**
     * 导出应用数据。
     */
    @GetMapping("/export")
    @Operation(summary = "导出应用数据")
    @SaCheckPermission("system:app:export")
    public void export(@Parameter(description = "查询参数") SysAppQueryDto queryDto,
                       HttpServletResponse response) {
        List<SysApp> list = sysAppService.exportData(queryDto);
        ExcelExportUtil.export(list, Map.of(
                "id", "应用ID",
                "appCode", "应用编码",
                "appName", "应用名称",
                "icon", "图标",
                "basePath", "路径前缀",
                "defaultPath", "默认落地页",
                "sortOrder", "显示顺序",
                "status", "状态"
        ), "应用数据", response);
    }

    /**
     * 统计应用数量。
     */
    @GetMapping("/count")
    @Operation(summary = "统计应用数量")
    @SaCheckPermission("system:app:count")
    public long count(@Parameter(description = "查询参数") SysAppQueryDto queryDto) {
        return sysAppService.countWithQuery(queryDto);
    }
}
