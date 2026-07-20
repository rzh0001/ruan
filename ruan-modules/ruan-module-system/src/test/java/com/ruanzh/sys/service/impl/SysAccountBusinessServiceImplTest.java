package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SysAccountBusinessServiceImpl - 账户业务逻辑")
class SysAccountBusinessServiceImplTest {

    private SysAccountBusinessServiceImpl sysAccountBusinessService;

    private SysAccount normalAccount;
    private SysAccount deptLeaderAccount;
    private SysAccount activatedAccount;

    @BeforeEach
    void setUp() {
        sysAccountBusinessService = new SysAccountBusinessServiceImpl();

        normalAccount = new SysAccount();
        normalAccount.setId(1L);
        normalAccount.setIsDeptLeader(0);

        deptLeaderAccount = new SysAccount();
        deptLeaderAccount.setId(2L);
        deptLeaderAccount.setIsDeptLeader(1);

        activatedAccount = new SysAccount();
        activatedAccount.setId(3L);
        activatedAccount.setActivationDate(LocalDateTime.now());
    }

    @Test
    @DisplayName("isDeptLeader - 部门主管返回 true")
    void testIsDeptLeader_withLeader_shouldReturnTrue() {
        assertTrue(sysAccountBusinessService.isDeptLeader(deptLeaderAccount));
    }

    @Test
    @DisplayName("isDeptLeader - 非部门主管返回 false")
    void testIsDeptLeader_withNonLeader_shouldReturnFalse() {
        assertFalse(sysAccountBusinessService.isDeptLeader(normalAccount));
    }

    @Test
    @DisplayName("isDeptLeader - null 值返回 false")
    void testIsDeptLeader_withNull_shouldReturnFalse() {
        normalAccount.setIsDeptLeader(null);
        assertFalse(sysAccountBusinessService.isDeptLeader(normalAccount));
    }

    @Test
    @DisplayName("setAsDeptLeader - 标记为部门主管")
    void testSetAsDeptLeader_shouldSetTo1() {
        sysAccountBusinessService.setAsDeptLeader(normalAccount);
        assertEquals(1, normalAccount.getIsDeptLeader().intValue());
    }

    @Test
    @DisplayName("removeFromDeptLeader - 取消部门主管")
    void testRemoveFromDeptLeader_shouldSetTo0() {
        sysAccountBusinessService.removeFromDeptLeader(deptLeaderAccount);
        assertEquals(0, deptLeaderAccount.getIsDeptLeader().intValue());
    }

    @Test
    @DisplayName("getDataScope - 返回账户数据权限")
    void testGetDataScope_shouldReturnScope() {
        normalAccount.setDataScope(2);
        assertEquals(2, sysAccountBusinessService.getDataScope(normalAccount));
    }

    @Test
    @DisplayName("setDataScope - 设置数据权限")
    void testSetDataScope_shouldUpdateScope() {
        sysAccountBusinessService.setDataScope(normalAccount, 3);
        assertEquals(3, normalAccount.getDataScope().intValue());
    }

    @Test
    @DisplayName("isActivated - 已激活返回 true")
    void testIsActivated_withActivated_shouldReturnTrue() {
        assertTrue(sysAccountBusinessService.isActivated(activatedAccount));
    }

    @Test
    @DisplayName("isActivated - 未激活返回 false")
    void testIsActivated_withoutActivation_shouldReturnFalse() {
        assertFalse(sysAccountBusinessService.isActivated(normalAccount));
    }

    @Test
    @DisplayName("isActivationExpired - 未过期返回 false")
    void testIsActivationExpired_withNotExpired_shouldReturnFalse() {
        normalAccount.setActivationExpired(LocalDateTime.now().plusDays(1));
        assertFalse(sysAccountBusinessService.isActivationExpired(normalAccount));
    }

    @Test
    @DisplayName("isActivationExpired - 已过期返回 true")
    void testIsActivationExpired_withExpired_shouldReturnTrue() {
        normalAccount.setActivationExpired(LocalDateTime.now().minusDays(1));
        assertTrue(sysAccountBusinessService.isActivationExpired(normalAccount));
    }

    @Test
    @DisplayName("isActivationExpired - null 返回 false")
    void testIsActivationExpired_withNull_shouldReturnFalse() {
        assertFalse(sysAccountBusinessService.isActivationExpired(normalAccount));
    }
}
