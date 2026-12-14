package com.ruanzh.sys.controller;
import com.ruanzh.util.SaTokenUtils;
import java.util.UUID;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;

import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.SendEmailCodeReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.entity.dto.ChangePasswordReq;
import com.ruanzh.sys.entity.dto.SwitchDeptReq;
import com.ruanzh.sys.entity.dto.UpdateProfileReq;

import com.ruanzh.sys.service.AuthService;
import com.ruanzh.sys.service.biz.EmailVerificationCodeService;
import com.ruanzh.web.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;



/**
 * 认证控制器
 * 负责用户注册、登录、激活等认证相关功能
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "认证管理", description = "用户认证相关接口")
public class AuthController {

    private final AuthService authService;
    private final EmailVerificationCodeService emailVerificationCodeService;

    @PostMapping("/send-email-code")
    @Operation(summary = "发送邮箱验证码", description = "向指定邮箱发送登录验证码，60 秒内限发一次")
    public boolean sendEmailCode(@Valid @RequestBody SendEmailCodeReq req) {
        log.info("发送邮箱验证码请求: {}", req.getEmail());
        emailVerificationCodeService.sendCode(req.getEmail());
        return true;
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "用户名密码登录")
    public LoginRes login(@Valid @RequestBody LoginByPasswordReq loginReq) {
        log.info("账户登录请求: {}", loginReq.getLoginName());
        return authService.login(loginReq);
    }

    @PostMapping("/login-by-email")
    @Operation(summary = "邮箱登录", description = "邮箱验证码登录")
    public LoginRes loginByEmail(@Valid @RequestBody LoginByEmailReq loginReq) {
        log.info("邮箱登录请求: {}", loginReq.getEmail());
        return authService.loginByEmail(loginReq);
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "用户注册接口")
    public boolean register(@Valid @RequestBody RegisterReq registerReq) {
        log.info("账户注册请求: {}", registerReq.getLoginName());
        boolean success = authService.register(registerReq);
        if (!success) {
            throw new BusinessException("注册失败");
        }
        return true;
    }

    @GetMapping("/activate/{token}")
    @Operation(summary = "账户激活", description = "通过激活令牌激活账户")
    public String activate(@PathVariable("token") String token) {
        authService.activate(token);
        return "激活成功";
    }
    
    @PostMapping("/logout")
    @Operation(summary = "用户登出", description = "用户登出接口")
    public String logout() {
        log.info("用户登出: {}", StpUtil.getLoginIdDefaultNull());
        StpUtil.logout();
        return "登出成功";
    }

    @PostMapping("/change-password")
    @Operation(summary = "修改密码", description = "当前登录用户修改自己的密码（需原密码）")
    @com.ruanzh.annotation.OperationLog(module = "账号安全", action = "修改密码", recordParams = false)
    public String changePassword(@Valid @RequestBody ChangePasswordReq req) {
        UUID accountId = SaTokenUtils.getLoginIdAsUuid();
        authService.changePassword(accountId, req);
        return "密码修改成功";
    }

    @PutMapping("/profile")
    @Operation(summary = "更新个人资料", description = "当前登录用户更新昵称/手机号/邮箱/头像/真实姓名，仅非 null 字段生效")
    @com.ruanzh.annotation.OperationLog(module = "账号安全", action = "更新个人资料", recordParams = false)
    public LoginAccount updateProfile(@Valid @RequestBody UpdateProfileReq req) {
        UUID accountId = SaTokenUtils.getLoginIdAsUuid();
        if (accountId == null) {
            throw new BusinessException("未登录或登录已失效");
        }
        return authService.updateProfile(accountId, req);
    }

    @PostMapping("/reset-password")
    @Operation(summary = "重置密码", description = "按账户ID重置密码，仅管理员")
    @cn.dev33.satoken.annotation.SaCheckRole("admin")
    @com.ruanzh.annotation.OperationLog(module = "账号安全", action = "重置密码", recordParams = false)
    public String resetPassword(@RequestParam UUID accountId, @RequestParam String newPassword) {
        authService.resetPassword(accountId, newPassword);
        return "密码重置成功";
    }

    @GetMapping("/password-expired")
    @Operation(summary = "密码是否已过期", description = "当前登录用户密码是否已过期，需强制改密")
    public boolean passwordExpired() {
        // 未登录视为未过期（前端只对已登录用户调用）
        if (!StpUtil.isLogin()) {
            return false;
        }
        UUID accountId = SaTokenUtils.getLoginIdAsUuid();
        return authService.isPasswordExpired(accountId);
    }

    @GetMapping("/account-info")
    @Operation(summary = "获取用户信息", description = "获取当前登录用户信息")
    public LoginAccount getUserInfo() {
        // 检查登录状态
        StpUtil.checkLogin();
        
        // 从会话中获取登录账户信息
        LoginAccount loginAccount = (LoginAccount) StpUtil.getSession().get(Constants.LOGIN_USER_KEY);
        if (loginAccount == null) {
            throw new BusinessException("用户信息获取失败");
        }
        
        return loginAccount;
    }

    @PostMapping("/switch-dept")
    @SaCheckLogin
    @Operation(summary = "切换当前部门", description = "会话级切换当前部门上下文，重算数据权限（不重新登录）")
    public LoginAccount switchDept(@Valid @RequestBody SwitchDeptReq req) {
        UUID accountId = SaTokenUtils.getLoginIdAsUuid();
        return authService.switchDept(accountId, req.getDeptId());
    }

    @GetMapping("/check")
    @Operation(summary = "检查登录状态", description = "检查当前用户是否已登录")
    public boolean checkLogin() {
        return StpUtil.isLogin();
    }

    @GetMapping("/health")
    @Operation(summary = "健康检查", description = "检查认证服务是否正常")
    public String health() {
        return "认证服务运行正常";
    }
    
}
