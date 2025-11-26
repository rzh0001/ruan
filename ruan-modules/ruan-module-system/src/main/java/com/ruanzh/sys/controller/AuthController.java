package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.service.AuthService;
import io.github.linpeilie.Converter;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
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


    @GetMapping("/test")
    public boolean isLogin() {
        return true;
    }

    @PostMapping("/register")
    public boolean register(@Valid @RequestBody RegisterReq req) {
        Account account = converter.convert(req, Account.class);
        return authService.register(account);
    }

    @GetMapping("/activate/{token}")
    public String activate(@PathVariable("token") String token) {
        authService.activate(token);
        return "激活成功";
    }

    @PostMapping("/login")
    public LoginRes login(@Valid @RequestBody LoginByPasswordReq req) {
        Account account = converter.convert(req, Account.class);
        return authService.login(account);
    }

    @PostMapping("/loginByEmail")
    public LoginRes loginByEmail(@Valid @RequestBody LoginByEmailReq req) {
        Account account = converter.convert(req, Account.class);
        return authService.loginByEmail(account);
    }
}
