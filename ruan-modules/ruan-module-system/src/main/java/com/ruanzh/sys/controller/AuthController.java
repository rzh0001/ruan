package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.service.AuthService;
import io.github.linpeilie.Converter;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

/**
 * AuthController TODO: 写注释
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@RequestMapping("/api/account")
public class AuthController {

    @Resource
    private AuthService authService;

    @Resource
    private Converter converter;

    @PostMapping("/register")
    public boolean register(@Valid @RequestBody RegisterReq req) {
        SysAccount sysAccount = new SysAccount();
        BeanUtils.copyProperties(req, sysAccount);
        return authService.register(sysAccount);
    }

    @GetMapping("/activate/{token}")
    public String activate(@PathVariable("token") String token) {
        authService.activate(token);
        return "激活成功";
    }

    @PostMapping("/login")
    public LoginRes login(@Valid @RequestBody LoginByPasswordReq req) {
        SysAccount sysAccount = new SysAccount();
        BeanUtils.copyProperties(req, sysAccount);
        return authService.login(sysAccount);
    }

    @PostMapping("/loginByEmail")
    public LoginRes loginByEmail(@Valid @RequestBody LoginByEmailReq req) {
        SysAccount sysAccount = new SysAccount();
        BeanUtils.copyProperties(req, sysAccount);
        return authService.loginByEmail(sysAccount);
    }
}
