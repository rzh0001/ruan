package com.ruanzh.user.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.user.entity.vo.UserApiKeyPermissionVO;
import com.ruanzh.user.service.biz.UserApiKeyPermissionBizService;
import com.ruanzh.base.BaseController;
import com.ruanzh.user.entity.dto.UserApiKeyCreateDto;
import com.ruanzh.user.entity.dto.UserApiKeyQueryDto;
import com.ruanzh.user.entity.dto.UserApiKeyScopesDto;
import com.ruanzh.user.entity.vo.UserApiKeyCreatedVO;
import com.ruanzh.user.entity.vo.UserApiKeyVO;
import com.ruanzh.user.service.UserApiKeyService;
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

import java.util.List;
import java.util.UUID;

/**
 * 用户 API Key 管理控制层（个人隐私域，自管：任意登录用户管理自己的 API Key）。
 *
 * <ul>
 *     <li>{@code POST /api/user/apikey} 创建：归属当前登录账户，secret 仅此一次返回，
 *         响应 {@code Cache-Control: no-store}，secret 禁止入日志/审计 params；</li>
 *     <li>{@code GET /api/user/apikey} 列表：只返回当前登录账户的 key，仅公开元数据，不含 secret；</li>
 *     <li>{@code DELETE /api/user/apikey/{id}} 置 {@code revoked=1}（仅当前账户的 key；他人 key → 404）；</li>
 *     <li>{@code POST /api/user/apikey/{id}/rotate} 新建一行、新 {@code pk_}+新 {@code sk_}，旧行
 *         {@code revoked=1} 立即吊销；</li>
 *     <li>{@code PUT /api/user/apikey/{id}/scopes} 改允许的接口权限码上限；</li>
 *     <li>{@code GET /api/user/apikey/scopes} 当前账户实际持有且 API Key 可达的接口权限码列表（含中文元数据）。</li>
 * </ul>
 *
 * <p><b>权限模型（owner 决策）：</b>不再需要 {@code sys:apikey:manage} 权限码（已移除
 * {@code @ApiKeyPermission}）；web 会话由 Sa-Token {@code SaInterceptor} 的 {@code checkLogin()}
 * 保证「已登录」（未登录 401），行级隔离由 {@code UserScopeProvider} 强制
 * {@code account_id = 当前登录账户}（超管/ALL 也不例外）。<b>API Key 认证的请求</b>调本控制器会被拒
 * （这些端点没有 {@code @RequirePermission}，{@code ApiKeyEndpointRegistry} 默认拒绝 403 且
 * {@code RequirePermissionInterceptor}(95) 对 apikey 无注解端点 403）——API Key 不能管理 API Key 自身。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "用户 API Key 管理接口（自管）")
@RequestMapping("/api/user/apikey")
@RequiredArgsConstructor
public class UserApiKeyController extends BaseController {

    private final UserApiKeyService userApiKeyService;
    private final UserApiKeyPermissionBizService permissionBizService;

    /**
     * 创建 API Key（归属当前登录账户）：secret 仅此一次返回（响应 Cache-Control: no-store，
     * 禁止入日志/审计 params）。
     */
    @PostMapping
    @Operation(summary = "创建 API Key")
    @OperationLog(module = "用户 API Key 管理", action = "创建", description = "创建当前账户的 API Key", recordParams = false)
    public Result<UserApiKeyCreatedVO> create(@Valid @RequestBody UserApiKeyCreateDto createDto,
                                              HttpServletResponse response) {
        noStore(response);
        return success(userApiKeyService.create(createDto));
    }

    /**
     * 列表：只返回当前登录账户的 key（仅公开 key 前缀/元数据，不含 secret）。
     */
    @GetMapping
    @Operation(summary = "API Key 列表")
    @OperationLog(module = "用户 API Key 管理", action = "列表", description = "查询当前账户的 API Key 列表", recordParams = false)
    public Result<Page<UserApiKeyVO>> page(@Valid @Parameter(description = "查询条件") UserApiKeyQueryDto queryDto) {
        return success(userApiKeyService.pageQuery(queryDto));
    }

    /**
     * 吊销 API Key（仅当前账户的 key；置 revoked=1，不物理/逻辑删除）。
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "吊销 API Key")
    @OperationLog(module = "用户 API Key 管理", action = "吊销", description = "吊销当前账户的 API Key", recordParams = false)
    public Result<Void> revoke(@PathVariable @Parameter(description = "API Key ID") UUID id) {
        userApiKeyService.revoke(id);
        return success();
    }

    /**
     * 轮换 API Key：新建一行并立即吊销旧行；新 secret 仅此一次返回（no-store，禁止入日志/审计）。
     */
    @PostMapping("/{id}/rotate")
    @Operation(summary = "轮换 API Key")
    @OperationLog(module = "用户 API Key 管理", action = "轮换", description = "轮换当前账户的 API Key", recordParams = false)
    public Result<UserApiKeyCreatedVO> rotate(@PathVariable @Parameter(description = "旧 API Key ID") UUID id,
                                              HttpServletResponse response) {
        noStore(response);
        return success(userApiKeyService.rotate(id));
    }

    /**
     * 修改允许的接口权限码上限（仅当前账户的 key；写入校验 ⊆ 账户实际可达码）。
     */
    @PutMapping("/{id}/scopes")
    @Operation(summary = "修改 API Key 接口权限")
    @OperationLog(module = "用户 API Key 管理", action = "修改接口权限", description = "修改当前账户 API Key 允许的接口权限码", recordParams = true)
    public Result<UserApiKeyVO> updateAllowedPermissionCodes(
            @PathVariable @Parameter(description = "API Key ID") UUID id,
            @Valid @RequestBody UserApiKeyScopesDto scopesDto) {
        return success(userApiKeyService.updateAllowedPermissionCodes(id, scopesDto.allowedPermissionCodes()));
    }

    /**
     * 当前账户实际持有且 API Key 可达的接口权限码列表（含中文名/描述/分组，供前端勾选）。
     *
     * <p>仅需登录（与其它自管端点一致）；无 {@code @RequirePermission}，API Key 认证请求调本端点会被
     * {@code RequirePermissionInterceptor}(95) 默认拒绝 403。</p>
     */
    @GetMapping("/scopes")
    @Operation(summary = "账户可达接口权限列表")
    @OperationLog(module = "用户 API Key 管理", action = "查询接口权限列表", description = "查询当前账户实际可达的 API Key 接口权限", recordParams = false)
    public Result<List<UserApiKeyPermissionVO>> scopes() {
        var snapshot = com.ruanzh.context.LoginAccountContext.get();
        UUID accountId = snapshot != null && snapshot.loggedIn() && snapshot.loginAccount() != null
                && snapshot.loginAccount().getId() != null
                ? snapshot.loginAccount().getId()
                : com.ruanzh.util.SaTokenUtils.getLoginIdAsUuid();
        return success(permissionBizService.reachablePermissions(accountId));
    }

    /** 含 secret 的响应必须 no-store，禁止缓存/落中间层日志。 */
    private static void noStore(HttpServletResponse response) {
        if (response != null) {
            response.setHeader("Cache-Control", "no-store");
            response.setHeader("Pragma", "no-cache");
        }
    }
}
