package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.entity.dto.RegisterReqToAccountMapper;
import com.ruanzh.sys.service.AuthService;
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
    private RegisterReqToAccountMapper registerReqToAccountMapper;


    @GetMapping("/test")
    public boolean isLogin() {
        return true;
    }

    @PostMapping("/register")
    public boolean register(@Valid @RequestBody RegisterReq req) {
        Account account = registerReqToAccountMapper.convert(req);
        return authService.register(account);
    }

    @GetMapping("/activate/{token}")
    public String activate(@PathVariable("token") String token) {
        authService.activate(token);
        return "激活成功";
    }

    public boolean login(String username, String password) {
        return true;
    }
}
