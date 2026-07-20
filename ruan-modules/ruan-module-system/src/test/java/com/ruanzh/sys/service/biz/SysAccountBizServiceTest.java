package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.SysAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SysAccountBizService 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysAccountBizService - 账户业务服务")
class SysAccountBizServiceTest {

    @Mock
    private SysAccountService sysAccountService;

    @Mock
    private SysAccountMapper sysAccountMapper;

    @InjectMocks
    private SysAccountBizService sysAccountBizService;

    private SysAccount account;

    @BeforeEach
    void setUp() {
        account = new SysAccount();
        account.setId(1L);
        account.setLoginName("testuser");
        account.setEmail("test@example.com");
        account.setStatus(1);
        account.setActivationToken("token123");
        account.setActivationExpired(LocalDateTime.now().plusDays(1));
    }

    // ========== findByLoginName ==========

    @Test
    @DisplayName("findByLoginName - null 返回 empty")
    void testFindByLoginName_withNull_shouldReturnEmpty() {
        Optional<SysAccount> result = sysAccountBizService.findByLoginName(null);

        assertTrue(result.isEmpty());
        verify(sysAccountService, never()).getMapper();
    }

    @Test
    @DisplayName("findByLoginName - 空字符串返回 empty")
    void testFindByLoginName_withEmpty_shouldReturnEmpty() {
        Optional<SysAccount> result = sysAccountBizService.findByLoginName("");

        assertTrue(result.isEmpty());
        verify(sysAccountService, never()).getMapper();
    }

    @Test
    @DisplayName("findByLoginName - 存在返回账户")
    void testFindByLoginName_withFound_shouldReturnAccount() {
        when(sysAccountService.getMapper()).thenReturn(sysAccountMapper);
        when(sysAccountMapper.selectOneByQuery(any())).thenReturn(account);

        Optional<SysAccount> result = sysAccountBizService.findByLoginName("testuser");

        assertTrue(result.isPresent());
        assertEquals("testuser", result.get().getLoginName());
        verify(sysAccountService).getMapper();
        verify(sysAccountMapper).selectOneByQuery(any());
    }

    @Test
    @DisplayName("findByLoginName - 不存在返回 empty")
    void testFindByLoginName_withNotFound_shouldReturnEmpty() {
        when(sysAccountService.getMapper()).thenReturn(sysAccountMapper);
        when(sysAccountMapper.selectOneByQuery(any())).thenReturn(null);

        Optional<SysAccount> result = sysAccountBizService.findByLoginName("nonexistent");

        assertTrue(result.isEmpty());
    }

    // ========== findByEmail ==========

    @Test
    @DisplayName("findByEmail - null 返回 empty")
    void testFindByEmail_withNull_shouldReturnEmpty() {
        Optional<SysAccount> result = sysAccountBizService.findByEmail(null);

        assertTrue(result.isEmpty());
        verify(sysAccountService, never()).getMapper();
    }

    @Test
    @DisplayName("findByEmail - 存在返回账户")
    void testFindByEmail_withFound_shouldReturnAccount() {
        when(sysAccountService.getMapper()).thenReturn(sysAccountMapper);
        when(sysAccountMapper.selectOneByQuery(any())).thenReturn(account);

        Optional<SysAccount> result = sysAccountBizService.findByEmail("test@example.com");

        assertTrue(result.isPresent());
        assertEquals("test@example.com", result.get().getEmail());
    }

    // ========== findByActivationToken ==========

    @Test
    @DisplayName("findByActivationToken - null 返回 empty")
    void testFindByActivationToken_withNull_shouldReturnEmpty() {
        Optional<SysAccount> result = sysAccountBizService.findByActivationToken(null);

        assertTrue(result.isEmpty());
        verify(sysAccountService, never()).getMapper();
    }

    @Test
    @DisplayName("findByActivationToken - 存在返回账户")
    void testFindByActivationToken_withFound_shouldReturnAccount() {
        when(sysAccountService.getMapper()).thenReturn(sysAccountMapper);
        when(sysAccountMapper.selectOneByQuery(any())).thenReturn(account);

        Optional<SysAccount> result = sysAccountBizService.findByActivationToken("token123");

        assertTrue(result.isPresent());
        assertEquals("token123", result.get().getActivationToken());
    }

    // ========== existsByLoginName ==========

    @Test
    @DisplayName("existsByLoginName - 存在返回 true")
    void testExistsByLoginName_withExists_shouldReturnTrue() {
        when(sysAccountService.getMapper()).thenReturn(sysAccountMapper);
        when(sysAccountMapper.selectOneByQuery(any())).thenReturn(account);

        boolean result = sysAccountBizService.existsByLoginName("testuser");

        assertTrue(result);
    }

    @Test
    @DisplayName("existsByLoginName - 不存在返回 false")
    void testExistsByLoginName_withNotExists_shouldReturnFalse() {
        when(sysAccountService.getMapper()).thenReturn(sysAccountMapper);
        when(sysAccountMapper.selectOneByQuery(any())).thenReturn(null);

        boolean result = sysAccountBizService.existsByLoginName("nonexistent");

        assertFalse(result);
    }

    // ========== existsByEmail ==========

    @Test
    @DisplayName("existsByEmail - 存在返回 true")
    void testExistsByEmail_withExists_shouldReturnTrue() {
        when(sysAccountService.getMapper()).thenReturn(sysAccountMapper);
        when(sysAccountMapper.selectOneByQuery(any())).thenReturn(account);

        boolean result = sysAccountBizService.existsByEmail("test@example.com");

        assertTrue(result);
    }

    // ========== isActivationExpired ==========

    @Test
    @DisplayName("isActivationExpired - 未过期返回 false")
    void testIsActivationExpired_withNotExpired_shouldReturnFalse() {
        account.setActivationExpired(LocalDateTime.now().plusDays(1));

        boolean result = sysAccountBizService.isActivationExpired(account);

        assertFalse(result);
    }

    @Test
    @DisplayName("isActivationExpired - 已过期返回 true")
    void testIsActivationExpired_withExpired_shouldReturnTrue() {
        account.setActivationExpired(LocalDateTime.now().minusDays(1));

        boolean result = sysAccountBizService.isActivationExpired(account);

        assertTrue(result);
    }

    @Test
    @DisplayName("isActivationExpired - null 返回 false")
    void testIsActivationExpired_withNull_shouldReturnFalse() {
        account.setActivationExpired(null);

        boolean result = sysAccountBizService.isActivationExpired(account);

        assertFalse(result);
    }

    // ========== isAccountValid ==========

    @Test
    @DisplayName("isAccountValid - null 返回 false")
    void testIsAccountValid_withNull_shouldReturnFalse() {
        boolean result = sysAccountBizService.isAccountValid(null);

        assertFalse(result);
    }

    @Test
    @DisplayName("isAccountValid - status=1 返回 true")
    void testIsAccountValid_withStatus1_shouldReturnTrue() {
        account.setStatus(1);

        boolean result = sysAccountBizService.isAccountValid(account);

        assertTrue(result);
    }

    @Test
    @DisplayName("isAccountValid - status=0 返回 false")
    void testIsAccountValid_withStatus0_shouldReturnFalse() {
        account.setStatus(0);

        boolean result = sysAccountBizService.isAccountValid(account);

        assertFalse(result);
    }

    // ========== getUserAccessibleDeptIds ==========

    @Test
    @DisplayName("getUserAccessibleDeptIds - 返回空列表（当前实现）")
    void testGetUserAccessibleDeptIds_shouldReturnEmptyList() {
        var result = sysAccountBizService.getUserAccessibleDeptIds(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // ========== clearUserPermissionCache ==========

    @Test
    @DisplayName("clearUserPermissionCache - 不抛异常")
    void testClearUserPermissionCache_shouldNotThrow() {
        assertDoesNotThrow(() -> sysAccountBizService.clearUserPermissionCache(1L));
    }
}
