package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.apikey.ApiKeyPermission;
import com.ruanzh.base.BaseController;
import com.ruanzh.sys.entity.dto.SysApiKeyCreateDto;
import com.ruanzh.sys.entity.dto.SysApiKeyQueryDto;
import com.ruanzh.sys.entity.dto.SysApiKeyScopesDto;
import com.ruanzh.sys.entity.vo.SysApiKeyCreatedVO;
import com.ruanzh.sys.entity.vo.SysApiKeyVO;
import com.ruanzh.sys.service.SysApiKeyService;
import com.ruanzh.web.domain.Result;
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

import java.util.UUID;

/**
 * API Key 生命周期控制层（全局认证基建，非业务模块）。
 *
 * <ul>
 *     <li>{@code POST /api/sys/apikey} 创建：secret 仅此一次返回，响应 {@code Cache-Control: no-store}，
 *         secret 禁止入日志/审计 params（{@link OperationLog#recordParams()} = false）；</li>
 *     <li>{@code GET /api/sys/apikey} 列表：仅公开 key 前缀/元数据，不含 secret；</li>
 *     <li>{@code DELETE /api/sys/apikey/{id}} 置 {@code revoked=1}（不物理/逻辑删）；</li>
 *     <li>{@code POST /api/sys/apikey/{id}/rotate} 新建一行、新 {@code pk_}+新 {@code sk_}，旧行
 *         {@code revoked=1} 立即吊销；新 secret 仅此一次返回；</li>
 *     <li>{@code PUT /api/sys/apikey/{id}/scopes} 改 scope 白名单。</li>
 * </ul>
 *
 * <p>权限码 {@code sys:apikey:manage}（系统管理员）用 {@link ApiKeyPermission} 标注：读
 * {@code LoginAccountContext} 快照，web 与 API Key 都生效、缺快照 fail-closed。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "API Key 管理接口")
@RequestMapping("/api/sys/apikey")
@RequiredArgsConstructor
public class SysApiKeyController extends BaseController {

    /** 系统管理员权限码（frozen 契约外扩展码，迁移 V25 种子并仅授予 admin 角色）。 */
    public static final String PERMISSION_MANAGE = "sys:apikey:manage";

    private final SysApiKeyService sysApiKeyService;

    /**
     * 创建 API Key：secret 仅此一次返回（响应 Cache-Control: no-store，禁止入日志/审计 params）。
     */
    @PostMapping
    @Operation(summary = "创建 API Key")
    @ApiKeyPermission(PERMISSION_MANAGE)
    @OperationLog(module = "API Key 管理", action = "创建", description = "创建 API Key", recordParams = false)
    public Result<SysApiKeyCreatedVO> create(@Valid @RequestBody SysApiKeyCreateDto createDto,
                                              HttpServletResponse response) {
        noStore(response);
        return success(sysApiKeyService.create(createDto));
    }

    /**
     * 列表：仅公开 key 前缀/元数据（不含 secret）。
     */
    @GetMapping
    @Operation(summary = "API Key 列表")
    @ApiKeyPermission(PERMISSION_MANAGE)
    @OperationLog(module = "API Key 管理", action = "列表", description = "查询 API Key 列表", recordParams = false)
    public Result<Page<SysApiKeyVO>> page(@Valid @Parameter(description = "查询条件") SysApiKeyQueryDto queryDto) {
        return success(sysApiKeyService.pageQuery(queryDto));
    }

    /**
     * 吊销 API Key（置 revoked=1，不物理/逻辑删除）。
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "吊销 API Key")
    @ApiKeyPermission(PERMISSION_MANAGE)
    @OperationLog(module = "API Key 管理", action = "吊销", description = "吊销 API Key", recordParams = false)
    public Result<Void> revoke(@PathVariable @Parameter(description = "API Key ID") UUID id) {
        sysApiKeyService.revoke(id);
        return success();
    }

    /**
     * 轮换 API Key：新建一行并立即吊销旧行；新 secret 仅此一次返回（no-store，禁止入日志/审计）。
     */
    @PostMapping("/{id}/rotate")
    @Operation(summary = "轮换 API Key")
    @ApiKeyPermission(PERMISSION_MANAGE)
    @OperationLog(module = "API Key 管理", action = "轮换", description = "轮换 API Key", recordParams = false)
    public Result<SysApiKeyCreatedVO> rotate(@PathVariable @Parameter(description = "旧 API Key ID") UUID id,
                                              HttpServletResponse response) {
        noStore(response);
        return success(sysApiKeyService.rotate(id));
    }

    /**
     * 修改 scope 白名单。
     */
    @PutMapping("/{id}/scopes")
    @Operation(summary = "修改 API Key scope")
    @ApiKeyPermission(PERMISSION_MANAGE)
    @OperationLog(module = "API Key 管理", action = "修改scope", description = "修改 API Key scope", recordParams = true)
    public Result<SysApiKeyVO> updateScopes(@PathVariable @Parameter(description = "API Key ID") UUID id,
                                            @Valid @RequestBody SysApiKeyScopesDto scopesDto) {
        return success(sysApiKeyService.updateScopes(id, scopesDto.scopes()));
    }

    /** 含 secret 的响应必须 no-store，禁止缓存/落中间层日志。 */
    private static void noStore(HttpServletResponse response) {
        if (response != null) {
            response.setHeader("Cache-Control", "no-store");
            response.setHeader("Pragma", "no-cache");
        }
    }
}
