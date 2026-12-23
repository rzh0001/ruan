package com.ruanzh.sys.controller;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.apikey.ApiKeyPermission;
import com.ruanzh.sys.entity.dto.SysApiKeyCreateDto;
import com.ruanzh.sys.entity.vo.SysApiKeyCreatedVO;
import com.ruanzh.sys.entity.vo.SysApiKeyVO;
import com.ruanzh.sys.service.SysApiKeyService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * SysApiKeyController 契约：secret 响应 no-store、每个端点 @ApiKeyPermission("sys:apikey:manage") + @OperationLog、
 * 审计不记录 params（secret 禁止入日志/审计 params）。
 */
class SysApiKeyControllerContractTest {

    private final SysApiKeyService service = mock(SysApiKeyService.class);

    private Method method(String name, Class<?>... params) throws Exception {
        return SysApiKeyController.class.getDeclaredMethod(name, params);
    }

    @Test
    void create_rotate_responsesAreNoStore_andAuditDoesNotRecordParams() throws Exception {
        SysApiKeyCreatedVO created = new SysApiKeyCreatedVO(UUID.randomUUID(), UUID.randomUUID(), "k",
                "pk_8f3a1b2c9d0e1f2a", "sk_secret_only_once", List.of("file:upload"), null, null);
        when(service.create(any())).thenReturn(created);
        when(service.rotate(any())).thenReturn(created);
        SysApiKeyController controller = new SysApiKeyController(service);

        MockHttpServletResponse createResp = new MockHttpServletResponse();
        Result<SysApiKeyCreatedVO> result = controller.create(
                new SysApiKeyCreateDto(UUID.randomUUID(), "k", List.of("file:upload"), null), createResp);
        assertEquals(created, result.getData());
        assertEquals("no-store", createResp.getHeader("Cache-Control"), "含 secret 的响应必须 Cache-Control: no-store");
        assertEquals("no-cache", createResp.getHeader("Pragma"));

        MockHttpServletResponse rotateResp = new MockHttpServletResponse();
        controller.rotate(UUID.randomUUID(), rotateResp);
        assertEquals("no-store", rotateResp.getHeader("Cache-Control"));

        OperationLog createLog = method("create", SysApiKeyCreateDto.class, jakarta.servlet.http.HttpServletResponse.class)
                .getAnnotation(OperationLog.class);
        assertNotNull(createLog);
        assertEquals(false, createLog.recordParams(), "secret 禁止入审计 params");
        OperationLog rotateLog = method("rotate", UUID.class, jakarta.servlet.http.HttpServletResponse.class)
                .getAnnotation(OperationLog.class);
        assertEquals(false, rotateLog.recordParams(), "轮换 secret 禁止入审计 params");
    }

    @Test
    void everyEndpoint_hasManagePermissionAndOperationLog() throws Exception {
        for (Method m : SysApiKeyController.class.getDeclaredMethods()) {
            boolean endpoint = m.isAnnotationPresent(PostMapping.class)
                    || m.isAnnotationPresent(GetMapping.class)
                    || m.isAnnotationPresent(PutMapping.class)
                    || m.isAnnotationPresent(DeleteMapping.class);
            if (!endpoint) {
                continue;
            }
            ApiKeyPermission permission = m.getAnnotation(ApiKeyPermission.class);
            assertNotNull(permission, "@ApiKeyPermission 缺失: " + m.getName());
            assertEquals("sys:apikey:manage", permission.value(), "权限码必须 sys:apikey:manage: " + m.getName());
            assertNotNull(m.getAnnotation(OperationLog.class), "apikey 可达端点必须带 @OperationLog: " + m.getName());
        }
        assertNotNull(method("create", SysApiKeyCreateDto.class, jakarta.servlet.http.HttpServletResponse.class)
                .getAnnotation(PostMapping.class));
        assertNotNull(method("page", com.ruanzh.sys.entity.dto.SysApiKeyQueryDto.class)
                .getAnnotation(GetMapping.class));
        assertNotNull(method("revoke", UUID.class).getAnnotation(DeleteMapping.class));
        assertNotNull(method("rotate", UUID.class, jakarta.servlet.http.HttpServletResponse.class)
                .getAnnotation(PostMapping.class));
        assertNotNull(method("updateScopes", UUID.class, com.ruanzh.sys.entity.dto.SysApiKeyScopesDto.class)
                .getAnnotation(PutMapping.class));
        assertEquals("sys:apikey:manage", SysApiKeyController.PERMISSION_MANAGE);
    }

    @Test
    void updateScopes_delegates_andNoStoreNotSetForPlainMetadata() throws Exception {
        SysApiKeyVO vo = new SysApiKeyVO(UUID.randomUUID(), UUID.randomUUID(), "k", "pk_x", List.of("a"), null, null, 0, null);
        when(service.updateScopes(eq(vo.id()), eq(List.of("a")))).thenReturn(vo);
        SysApiKeyController controller = new SysApiKeyController(service);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        Result<SysApiKeyVO> result = controller.updateScopes(vo.id(),
                new com.ruanzh.sys.entity.dto.SysApiKeyScopesDto(List.of("a")));
        assertEquals(vo, result.getData());
        assertEquals(null, resp.getHeader("Cache-Control"), "非 secret 响应不强制 no-store（未写响应头）");
        Result<com.mybatisflex.core.paginate.Page<SysApiKeyVO>> page = controller.page(
                new com.ruanzh.sys.entity.dto.SysApiKeyQueryDto(null, null, 1, 20));
        assertTrue(page.getCode() == 200);
    }
}
