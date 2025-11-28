package com.ruanzh.sys.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * TestController 测试自动包装返回值
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@RequestMapping("/api/test")
public class TestController {

    //    @SaIgnore
    @GetMapping("string")
    public String string() {
        return "string";
    }

    @SaIgnore
    @GetMapping("trueOrFalse")
    public Boolean trueOrFalse() {
        return true;
    }

}
