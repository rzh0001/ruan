package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.UpdateProfileReq;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * {@link AuthServiceImpl#updateProfile(UUID, UpdateProfileReq)} 的前置校验：
 * 登录人身份一致性、用户存在性、邮箱/手机号唯一性（排除自身）。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplUpdateProfileTest {

    @Mock
    private SysAccountService sysAccountService;

    @Mock
    private SysAccountBizService sysAccountBizService;

    @InjectMocks
    private AuthServiceImpl service;

    private final UUID accountId = UUID.randomUUID();

    /** service 层防御纵深：accountId 必须是当前登录人。 */
    @Test
    void otherAccountId_isRejected() {
        UpdateProfileReq req = new UpdateProfileReq();
        req.setNickname("新昵称");
        try (MockedStatic<SaTokenUtils> sa = mockStatic(SaTokenUtils.class)) {
            sa.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(UUID.randomUUID());
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.updateProfile(accountId, req));
            assertEquals("只能修改当前登录账户的资料", ex.getMessage());
        }
    }

    @Test
    void missingAccount_isRejected() {
        when(sysAccountService.getById(accountId)).thenReturn(null);

        UpdateProfileReq req = new UpdateProfileReq();
        req.setNickname("新昵称");
        try (MockedStatic<SaTokenUtils> sa = mockStatic(SaTokenUtils.class)) {
            sa.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(accountId);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.updateProfile(accountId, req));
            assertEquals("用户不存在", ex.getMessage());
        }
    }

    @Test
    void duplicateEmailOfAnotherAccount_isRejected() {
        SysAccount self = new SysAccount();
        self.setId(accountId);
        when(sysAccountService.getById(accountId)).thenReturn(self);

        SysAccount other = new SysAccount();
        other.setId(UUID.randomUUID());
        when(sysAccountBizService.findByEmail("taken@example.com")).thenReturn(Optional.of(other));

        UpdateProfileReq req = new UpdateProfileReq();
        req.setEmail("taken@example.com");
        try (MockedStatic<SaTokenUtils> sa = mockStatic(SaTokenUtils.class)) {
            sa.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(accountId);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.updateProfile(accountId, req));
            assertEquals("邮箱已被使用", ex.getMessage());
        }
    }

    @Test
    void duplicateMobileOfAnotherAccount_isRejected() {
        SysAccount self = new SysAccount();
        self.setId(accountId);
        when(sysAccountService.getById(accountId)).thenReturn(self);

        SysAccount other = new SysAccount();
        other.setId(UUID.randomUUID());
        when(sysAccountBizService.findByMobile("13800138000")).thenReturn(Optional.of(other));

        UpdateProfileReq req = new UpdateProfileReq();
        req.setMobile("13800138000");
        try (MockedStatic<SaTokenUtils> sa = mockStatic(SaTokenUtils.class)) {
            sa.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(accountId);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.updateProfile(accountId, req));
            assertEquals("手机号已被使用", ex.getMessage());
        }
    }
}
