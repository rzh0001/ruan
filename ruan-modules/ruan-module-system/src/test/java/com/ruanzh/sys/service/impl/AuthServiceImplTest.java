package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RandomUtils;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.web.exception.PasswordErrorEx;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * AuthServiceImpl 单元测试
 * <p>
 * 验证登录/注册/邮箱登录关键路径的正确性
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthServiceImpl - 登录/注册关键路径")
class AuthServiceImplTest {

    @Mock
    private SysAccountService sysAccountService;
    @Mock
    private SysAccountBizService sysAccountBizService;
    @Mock
    private AccountMapper accountMapper;
    @Mock
    private RandomUtils randomUtil;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private IpUtil ipUtil;
    @Mock
    private PermissionLoadService permissionLoadService;

    @InjectMocks
    private AuthServiceImpl authService;

    private SysAccount normalAccount;
    private LoginByPasswordReq loginReq;

    @BeforeEach
    void setUp() {
        normalAccount = new SysAccount();
        normalAccount.setId(1L);
        normalAccount.setLoginName("testuser");
        normalAccount.setPassword("$2a$12$dummyHashedPasswordForTesting");
        normalAccount.setStatus(1); // STATUS_ACTIVATE

        loginReq = new LoginByPasswordReq();
        loginReq.setLoginName("testuser");
    }

    @Test
    @DisplayName("注册成功 - 应保存账户并发布事件")
    void testRegister_shouldSucceed() {
        RegisterReq registerReq = new RegisterReq();
        registerReq.setLoginName("newuser");
        registerReq.setPassword("Pass123!");
        registerReq.setEmail("new@test.com");

        when(sysAccountBizService.findByLoginName("newuser")).thenReturn(Optional.empty());
        when(sysAccountBizService.findByEmail("new@test.com")).thenReturn(Optional.empty());

        boolean result = authService.register(registerReq);

        assertTrue(result);
        verify(accountMapper).insert(any(SysAccount.class));
        verify(eventPublisher).publishEvent(any());
    }

    @Test
    @DisplayName("注册 - 登录名已存在应抛 BusinessException")
    void testRegister_withDuplicateLoginName_shouldThrow() {
        RegisterReq registerReq = new RegisterReq();
        registerReq.setLoginName("existing");
        registerReq.setPassword("Pass123!");
        registerReq.setEmail("new@test.com");

        when(sysAccountBizService.findByLoginName("existing"))
                .thenReturn(Optional.of(new SysAccount()));

        assertThrows(BusinessException.class, () -> authService.register(registerReq),
                "重复登录名应抛 BusinessException");
        verify(accountMapper, never()).insert(any());
    }

    @Test
    @DisplayName("注册 - 邮箱已存在应抛 BusinessException")
    void testRegister_withDuplicateEmail_shouldThrow() {
        RegisterReq registerReq = new RegisterReq();
        registerReq.setLoginName("newuser2");
        registerReq.setPassword("Pass123!");
        registerReq.setEmail("dup@test.com");

        when(sysAccountBizService.findByLoginName("newuser2")).thenReturn(Optional.empty());
        when(sysAccountBizService.findByEmail("dup@test.com"))
                .thenReturn(Optional.of(new SysAccount()));

        assertThrows(BusinessException.class, () -> authService.register(registerReq),
                "重复邮箱应抛 BusinessException");
        verify(accountMapper, never()).insert(any());
    }

    @Test
    @DisplayName("登录 - 用户名不存在应抛 BusinessException")
    void testLogin_withNonExistentUsername_shouldThrow() {
        when(sysAccountBizService.findByLoginName("nonexistent"))
                .thenReturn(Optional.empty());

        LoginByPasswordReq req = new LoginByPasswordReq();
        req.setLoginName("nonexistent");

        assertThrows(BusinessException.class, () -> authService.login(req),
                "不存在的用户名应抛 BusinessException");
    }
}
