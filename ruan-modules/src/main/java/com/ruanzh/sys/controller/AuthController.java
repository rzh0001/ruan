package com.ruanzh.sys.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AuthController TODO: 写注释
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @GetMapping("/test")
    public boolean isLogin() {
        return true;
    }
}
