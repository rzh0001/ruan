package com.ruanzh.sys.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.entity.dto.UserInfoRes;
import com.ruanzh.sys.service.AuthService;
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

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "用户名密码登录")
    public LoginRes login(@Valid @RequestBody LoginByPasswordReq loginReq) {
        log.info("账户登录请求: {}", loginReq.getLoginName());
        
        return authService.login(loginReq);
    }

    @PostMapping("/loginByEmail")
    @Operation(summary = "邮箱登录", description = "邮箱验证码登录")
    public LoginRes loginByEmail(@Valid @RequestBody LoginByEmailReq loginReq) {
        log.info("邮箱登录请求: {}", loginReq.getEmail());
        
        return authService.loginByEmail(loginReq);
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "用户注册接口")
    public boolean register(@Valid @RequestBody RegisterReq registerReq) {
        log.info("账户注册请求: {}", registerReq.getLoginName());
        
        return authService.register(registerReq);
    }

    @GetMapping("/activate/{token}")
    @Operation(summary = "账户激", description = "通过激活令牌激活账")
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

    @GetMapping("/userinfo")
    @Operation(summary = "获取用户信息", description = "获取当前登录用户信息")
    public UserInfoRes getUserInfo() {
        // 检查登录状�?
        StpUtil.checkLogin();
        
        // 从会话中获取登录账户信息
        LoginAccount loginAccount = (LoginAccount) StpUtil.getSession().get(Constants.LOGIN_USER_KEY);
        if (loginAccount == null) {
            throw new RuntimeException("用户信息获取失败");
        }
        
        return authService.buildUserInfoRes(loginAccount);
    }

    @GetMapping("/check")
    @Operation(summary = "检查登录状", description = "检查当前用户是否已登录")
    public boolean checkLogin() {
        return StpUtil.isLogin();
    }

    @GetMapping("/health")
    @Operation(summary = "健康检", description = "检查认证服务是否正")
    public String health() {
        return "认证服务运行正常";
    }
}