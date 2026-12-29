package com.ruanzh.user.controller;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.user.entity.dto.UserApiKeyCreateDto;
import com.ruanzh.user.entity.dto.UserApiKeyQueryDto;
import com.ruanzh.user.entity.dto.UserApiKeyScopesDto;
import com.ruanzh.user.entity.vo.UserApiKeyCreatedVO;
import com.ruanzh.user.entity.vo.UserApiKeyPermissionVO;
import com.ruanzh.user.entity.vo.UserApiKeyVO;
import com.ruanzh.user.service.UserApiKeyService;
import com.ruanzh.user.service.biz.UserApiKeyPermissionBizService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * UserApiKeyController 契约（用户自管，个人隐私域）：
 * <ul>
 *     <li>路径 {@code /api/user/apikey}（旧 {@code /api/sys/apikey} 已不存在）；</li>
 *     <li>secret 响应 no-store、每个端点 @OperationLog、审计不记录 params（secret 禁止入日志/审计 params）；</li>
 *     <li><b>不再需要权限码</b>：不得出现 {@code @RequirePermission}（自管：任意登录用户管理自己的 Key；
 *         API Key 请求因无 {@code @RequirePermission} 被默认拒绝 403）。</li>
 * </ul>
 */
class UserApiKeyControllerContractTest {

    private final UserApiKeyService service = mock(UserApiKeyService.class);
    private final UserApiKeyPermissionBizService permissionBizService = mock(UserApiKeyPermissionBizService.class);

    private Method method(String name, Class<?>... params) throws Exception {
        return UserApiKeyController.class.getDeclaredMethod(name, params);
    }

    @Test
    void create_rotate_responsesAreNoStore_andAuditDoesNotRecordParams() throws Exception {
        UserApiKeyCreatedVO created = new UserApiKeyCreatedVO(UUID.randomUUID(), UUID.randomUUID(), "k",
                "pk_8f3a1b2c9d0e1f2a", "sk_secret_only_once", List.of("pm:module:access"), null, null);
        when(service.create(any())).thenReturn(created);
        when(service.rotate(any())).thenReturn(created);
        UserApiKeyController controller = new UserApiKeyController(service, permissionBizService);

        MockHttpServletResponse createResp = new MockHttpServletResponse();
        Result<UserApiKeyCreatedVO> result = controller.create(
                new UserApiKeyCreateDto("k", List.of("pm:module:access"), null), createResp);
        assertEquals(created, result.getData());
        assertEquals("no-store", createResp.getHeader("Cache-Control"), "含 secret 的响应必须 Cache-Control: no-store");
        assertEquals("no-cache", createResp.getHeader("Pragma"));

        MockHttpServletResponse rotateResp = new MockHttpServletResponse();
        controller.rotate(UUID.randomUUID(), rotateResp);
        assertEquals("no-store", rotateResp.getHeader("Cache-Control"));

        OperationLog createLog = method("create", UserApiKeyCreateDto.class, jakarta.servlet.http.HttpServletResponse.class)
                .getAnnotation(OperationLog.class);
        assertNotNull(createLog);
        assertEquals(false, createLog.recordParams(), "secret 禁止入审计 params");
        OperationLog rotateLog = method("rotate", UUID.class, jakarta.servlet.http.HttpServletResponse.class)
                .getAnnotation(OperationLog.class);
        assertEquals(false, rotateLog.recordParams(), "轮换 secret 禁止入审计 params");
    }

    @Test
    void everyEndpoint_hasOperationLog_andNoRequirePermission() throws Exception {
        for (Method m : UserApiKeyController.class.getDeclaredMethods()) {
            boolean endpoint = m.isAnnotationPresent(PostMapping.class)
                    || m.isAnnotationPresent(GetMapping.class)
                    || m.isAnnotationPresent(PutMapping.class)
                    || m.isAnnotationPresent(DeleteMapping.class);
            if (!endpoint) {
                continue;
            }
            assertNotNull(m.getAnnotation(OperationLog.class), "apikey 端点必须带 @OperationLog: " + m.getName());
            assertFalse(m.isAnnotationPresent(RequirePermission.class),
                    "自管端点不得标注 @RequirePermission（API Key 不可访问）: " + m.getName());
        }
        assertNotNull(method("create", UserApiKeyCreateDto.class, jakarta.servlet.http.HttpServletResponse.class)
                .getAnnotation(PostMapping.class));
        assertNotNull(method("page", UserApiKeyQueryDto.class).getAnnotation(GetMapping.class));
        assertNotNull(method("revoke", UUID.class).getAnnotation(DeleteMapping.class));
        assertNotNull(method("rotate", UUID.class, jakarta.servlet.http.HttpServletResponse.class)
                .getAnnotation(PostMapping.class));
        assertNotNull(method("updateAllowedPermissionCodes", UUID.class, UserApiKeyScopesDto.class)
                .getAnnotation(PutMapping.class));
    }

    @Test
    void controllerPathIsUserScoped_andNoLegacySysPathOrPermissionConstant() {
        RequestMapping mapping = UserApiKeyController.class.getAnnotation(RequestMapping.class);
        assertNotNull(mapping);
        assertEquals(List.of("/api/user/apikey"), List.of(mapping.value()),
                "自管路径为 /api/user/apikey（旧 /api/sys/apikey 已不存在）");
        boolean hasLegacyPermissionConstant = false;
        for (java.lang.reflect.Field f : UserApiKeyController.class.getDeclaredFields()) {
            if (f.getName().toLowerCase().contains("manage")) {
                hasLegacyPermissionConstant = true;
            }
        }
        assertFalse(hasLegacyPermissionConstant, "Controller 不得再保留 sys:apikey:manage 权限码常量");
    }

    @Test
    void scopesEndpoint_isGetMapping_returnsReachablePermissionsWithMetadata() throws Exception {
        List<UserApiKeyPermissionVO> options = List.of(
                new UserApiKeyPermissionVO("pm:module:access", "项目模块-准入", "进入项目管理模块", "system", "pm"),
                new UserApiKeyPermissionVO("pm:task:read", "任务-查看", "查看任务", "project", "pm"));
        when(permissionBizService.reachablePermissions(any())).thenReturn(options);
        UserApiKeyController controller = new UserApiKeyController(service, permissionBizService);
        Result<List<UserApiKeyPermissionVO>> result = controller.scopes();
        assertEquals(options, result.getData(), "返回账户实际可达的接口权限（含中文元数据）");
        assertEquals(200, result.getCode());

        when(permissionBizService.reachablePermissions(any())).thenReturn(List.of());
        Result<List<UserApiKeyPermissionVO>> empty = controller.scopes();
        assertTrue(empty.getData().isEmpty(), "无可达权限时返回空列表");

        Method m = method("scopes");
        assertNotNull(m.getAnnotation(GetMapping.class), "scopes 端点必须 @GetMapping");
        assertEquals(List.of("/scopes"), List.of(m.getAnnotation(GetMapping.class).value()),
                "路径为 /scopes（拼在 /api/user/apikey 下 → /api/user/apikey/scopes）");
        assertNotNull(m.getAnnotation(OperationLog.class), "scopes 端点必须 @OperationLog");
        assertNotNull(m.getAnnotation(io.swagger.v3.oas.annotations.Operation.class));
        assertFalse(m.isAnnotationPresent(RequirePermission.class), "scopes 端点不得标注 @RequirePermission（自管）");
        assertEquals(0, m.getParameterCount(), "scopes() 无参数（无需路径变量）");
    }

    @Test
    void updateAllowedPermissionCodes_delegates_andNoStoreNotSetForPlainMetadata() throws Exception {
        UserApiKeyVO vo = new UserApiKeyVO(UUID.randomUUID(), UUID.randomUUID(), "k", "pk_x",
                List.of("pm:module:access"), null, null, 0, null);
        when(service.updateAllowedPermissionCodes(eq(vo.id()), eq(List.of("pm:module:access")))).thenReturn(vo);
        UserApiKeyController controller = new UserApiKeyController(service, permissionBizService);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        Result<UserApiKeyVO> result = controller.updateAllowedPermissionCodes(vo.id(),
                new UserApiKeyScopesDto(List.of("pm:module:access")));
        assertEquals(vo, result.getData());
        assertNull(resp.getHeader("Cache-Control"), "非 secret 响应不强制 no-store（未写响应头）");
        Result<com.mybatisflex.core.paginate.Page<UserApiKeyVO>> page = controller.page(
                new UserApiKeyQueryDto(null, 1, 20));
        assertTrue(page.getCode() == 200);
    }
}
