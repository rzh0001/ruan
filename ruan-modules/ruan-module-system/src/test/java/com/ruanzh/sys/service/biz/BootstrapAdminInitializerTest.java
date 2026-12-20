package com.ruanzh.sys.service.biz;

import com.ruanzh.AppProperties;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.util.PasswordUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link BootstrapAdminInitializer} 的口令注入测试：
 * 配置口令覆盖种子 hash、已改密账户不被覆盖、生产缺配置快速失败。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
class BootstrapAdminInitializerTest {

    @Mock
    private AppProperties appProperties;
    @Mock
    private AppProperties.BootstrapAdmin bootstrapAdmin;
    @Mock
    private SysAccountService sysAccountService;
    @Mock
    private SysAccountBizService sysAccountBizService;
    @Mock
    private Environment environment;

    @InjectMocks
    private BootstrapAdminInitializer initializer;

    @Test
    void configuredPassword_overwritesSeedHashAndKeepsMustChangeFlag() {
        SysAccount admin = admin(true);
        when(appProperties.getBootstrapAdmin()).thenReturn(bootstrapAdmin);
        when(bootstrapAdmin.getPassword()).thenReturn("Strong#2026");
        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(admin));

        initializer.run(null);

        ArgumentCaptor<SysAccount> captor = ArgumentCaptor.forClass(SysAccount.class);
        verify(sysAccountService).updateById(captor.capture());
        SysAccount saved = captor.getValue();
        assertTrue(PasswordUtil.verifyPassword("Strong#2026", saved.getPassword()));
        assertFalse(PasswordUtil.verifyPassword("admin123", saved.getPassword()));
        assertEquals(Boolean.TRUE, saved.getMustChangePassword());
        assertNotNull(saved.getPwdUpdateTime());
        assertEquals(admin.getVersion(), saved.getVersion());
    }

    @Test
    void alreadyChangedAdmin_isNotOverwrittenOnRestart() {
        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(admin(false)));

        initializer.run(null);

        verify(sysAccountService, never()).updateById(any());
        verifyNoAppPropertiesInteraction();
    }

    @Test
    void prodWithoutPassword_failsFast() {
        when(appProperties.getBootstrapAdmin()).thenReturn(bootstrapAdmin);
        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(admin(true)));
        when(environment.acceptsProfiles(any(Profiles.class))).thenReturn(true);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> initializer.run(null));
        assertTrue(ex.getMessage().contains("BOOTSTRAP_ADMIN_PASSWORD"));
        verify(sysAccountService, never()).updateById(any());
    }

    @Test
    void devWithoutPassword_skipsInitialization() {
        when(appProperties.getBootstrapAdmin()).thenReturn(bootstrapAdmin);
        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(admin(true)));

        assertDoesNotThrow(() -> initializer.run(null));
        verify(sysAccountService, never()).updateById(any());
    }

    private void verifyNoAppPropertiesInteraction() {
        verify(appProperties, never()).getBootstrapAdmin();
    }

    private static SysAccount admin(boolean mustChangePassword) {
        SysAccount account = new SysAccount();
        account.setId(UUID.randomUUID());
        account.setVersion(1L);
        account.setLoginName("admin");
        account.setPassword(PasswordUtil.encryptPassword("admin123"));
        account.setMustChangePassword(mustChangePassword);
        return account;
    }
}
