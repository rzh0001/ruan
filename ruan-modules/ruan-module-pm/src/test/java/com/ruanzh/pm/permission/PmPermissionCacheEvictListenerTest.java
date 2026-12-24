package com.ruanzh.pm.permission;

import com.ruanzh.sys.event.PermissionCacheEvictEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * {@link PmPermissionCacheEvictListener} 事件分派测试：按事件范围（ACCOUNT/ROLE/ALL）调用
 * {@link ProjectPermissionService} 对应失效方法；null/未知事件安全忽略；服务异常不影响事件发布方。
 */
@ExtendWith(MockitoExtension.class)
class PmPermissionCacheEvictListenerTest {

    @Mock
    private ProjectPermissionService projectPermissionService;

    @Test
    void accountEvent_evictsByAccount() {
        UUID accountId = UUID.randomUUID();
        PmPermissionCacheEvictListener listener = new PmPermissionCacheEvictListener(projectPermissionService);
        listener.onApplicationEvent(PermissionCacheEvictEvent.forAccount(this, accountId));
        verify(projectPermissionService).evictByAccount(accountId);
    }

    @Test
    void roleEvent_evictsByRole() {
        UUID roleId = UUID.randomUUID();
        PmPermissionCacheEvictListener listener = new PmPermissionCacheEvictListener(projectPermissionService);
        listener.onApplicationEvent(PermissionCacheEvictEvent.forRole(this, roleId));
        verify(projectPermissionService).evictByRole(roleId);
    }

    @Test
    void globalEvent_evictsAll() {
        PmPermissionCacheEvictListener listener = new PmPermissionCacheEvictListener(projectPermissionService);
        listener.onApplicationEvent(PermissionCacheEvictEvent.global(this));
        verify(projectPermissionService).evictAll();
    }

    @Test
    void nullEvent_orServiceException_isSwallowed() {
        PmPermissionCacheEvictListener listener = new PmPermissionCacheEvictListener(projectPermissionService);
        assertDoesNotThrow(() -> listener.onApplicationEvent(null));
        verifyNoInteractions(projectPermissionService);

        org.mockito.Mockito.doThrow(new IllegalStateException("boom"))
                .when(projectPermissionService).evictAll();
        assertDoesNotThrow(() -> listener.onApplicationEvent(PermissionCacheEvictEvent.global(this)));
    }
}
