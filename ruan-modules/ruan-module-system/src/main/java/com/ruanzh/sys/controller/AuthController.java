package com.ruanzh.sys.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.entity.dto.UserInfoRes;
import com.ruanzh.sys.service.AuthService;
import com.ruanzh.web.domain.Result;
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
    private final com.ruanzh.sys.dao.SysAccountMapper accountMapper;

    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "用户名密码登录")
    public Result<LoginRes> login(@Valid @RequestBody LoginByPasswordReq loginReq) {
        log.info("账户登录请求: {}", loginReq.getLoginName());
        
        try {
            LoginRes loginRes = authService.login(loginReq);
            return Result.success(loginRes);
        } catch (Exception e) {
            log.error("登录失败: {}", e.getMessage());
            return Result.error("登录失败: " + e.getMessage());
        }
    }

    @PostMapping("/loginByEmail")
    @Operation(summary = "邮箱登录", description = "邮箱验证码登录")
    public Result<LoginRes> loginByEmail(@Valid @RequestBody LoginByEmailReq loginReq) {
        log.info("邮箱登录请求: {}", loginReq.getEmail());
        
        try {
            LoginRes loginRes = authService.loginByEmail(loginReq);
            return Result.success(loginRes);
        } catch (Exception e) {
            log.error("邮箱登录失败: {}", e.getMessage());
            return Result.error("邮箱登录失败: " + e.getMessage());
        }
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "用户注册接口")
    public Result<Boolean> register(@Valid @RequestBody RegisterReq registerReq) {
        log.info("账户注册请求: {}", registerReq.getLoginName());
        
        try {
            boolean success = authService.register(registerReq);
            return success ? Result.success(true) : Result.error("注册失败");
        } catch (Exception e) {
            log.error("注册失败: {}", e.getMessage());
            return Result.error("注册失败: " + e.getMessage());
        }
    }

    @GetMapping("/activate/{token}")
    @Operation(summary = "账户激活", description = "通过激活令牌激活账户")
    public Result<String> activate(@PathVariable("token") String token) {
        try {
            authService.activate(token);
            return Result.success("激活成功");
        } catch (Exception e) {
            log.error("激活失败: {}", e.getMessage());
            return Result.error("激活失败: " + e.getMessage());
        }
    }
    
    @PostMapping("/activate-by-login-name/{loginName}")
    @Operation(summary = "通过登录名激活账户", description = "测试用API，直接通过登录名激活账户")
    public Result<String> activateByLoginName(@PathVariable("loginName") String loginName) {
        log.info("通过登录名激活账户: {}", loginName);
        
        try {
            authService.activateByLoginName(loginName);
            return Result.success("激活成功");
        } catch (Exception e) {
            log.error("激活失败: {}", e.getMessage());
            return Result.error("激活失败: " + e.getMessage());
        }
    }

    @PostMapping("/logout")
    @Operation(summary = "用户登出", description = "用户登出接口")
    public Result<String> logout() {
        log.info("用户登出: {}", StpUtil.getLoginIdDefaultNull());
        
        try {
            StpUtil.logout();
            return Result.success("登出成功");
        } catch (Exception e) {
            log.error("登出失败: {}", e.getMessage());
            return Result.error("登出失败: " + e.getMessage());
        }
    }

    @GetMapping("/userinfo")
    @Operation(summary = "获取用户信息", description = "获取当前登录用户信息")
    public Result<UserInfoRes> getUserInfo() {
        try {
            // 检查登录状态
            StpUtil.checkLogin();
            
            // 从会话中获取登录账户信息
            LoginAccount loginAccount = (LoginAccount) StpUtil.getSession().get(Constants.LOGIN_USER_KEY);
            if (loginAccount == null) {
                return Result.error("用户信息获取失败");
            }
            
            UserInfoRes userInfo = authService.buildUserInfoRes(loginAccount);
            return Result.success(userInfo);
        } catch (Exception e) {
            log.error("获取用户信息失败: {}", e.getMessage());
            return Result.error("获取用户信息失败: " + e.getMessage());
        }
    }

    @GetMapping("/check")
    @Operation(summary = "检查登录状态", description = "检查当前用户是否已登录")
    public Result<Boolean> checkLogin() {
        boolean isLogin = StpUtil.isLogin();
        return Result.success(isLogin);
    }

    @GetMapping("/health")
    @Operation(summary = "健康检查", description = "检查认证服务是否正常")
    public Result<String> health() {
        return Result.success("认证服务运行正常");
    }
    
    @PostMapping("/test-password/{loginName}")
    @Operation(summary = "测试密码", description = "测试用户密码加密")
    public Result<String> testPassword(@PathVariable String loginName, @RequestParam String password) {
        log.info("测试用户密码: {} / {}", loginName, password);
        
        try {
            var account = authService.findByLoginName(loginName);
            if (account.isEmpty()) {
                return Result.error("用户不存在");
            }
            
            String dbPassword = account.get().getPassword();
            String inputPasswordHash = com.ruanzh.util.PasswordUtil.encryptPassword(password);
            
            String result = String.format("用户: %s\n数据库密码: %s\n输入密码加密: %s\n比较结果: %s", 
                loginName, dbPassword, inputPasswordHash, dbPassword.equals(inputPasswordHash));
            return Result.success(result);
        } catch (Exception e) {
            return Result.error("错误: " + e.getMessage());
        }
    }
    
    @PostMapping("/fix-password/{loginName}")
    @Operation(summary = "修复用户密码", description = "将用户密码更新为加密格式")
    public Result<String> fixPassword(@PathVariable String loginName, @RequestParam String password) {
        log.info("修复用户密码: {}", loginName);
        
        try {
            var account = authService.findByLoginName(loginName);
            if (account.isEmpty()) {
                return Result.error("用户不存在");
            }
            
            // 加密密码
            String encryptedPassword = com.ruanzh.util.PasswordUtil.encryptPassword(password);
            
            // 使用原生SQL更新，避免拦截器问题
            int updated = accountMapper.updatePasswordAndStatus(loginName, encryptedPassword, 1);
            
            String result = String.format("密码修复成功\n用户: %s\n新密码(加密): %s", loginName, encryptedPassword);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error("错误: " + e.getMessage());
        }
    }
}