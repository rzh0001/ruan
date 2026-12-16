package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.vo.PasswordPolicyVO;
import com.ruanzh.sys.service.PasswordPolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公开密码策略接口，供注册页、修改密码页在用户输入时实时校验。
 *
 * 路径位于 /api/public/**（Sa-Token 放行，无需登录），且仅暴露非敏感的强度阈值，
 * 不包含任何用户数据或密钥。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/public")
@Tag(name = "公开-密码策略", description = "供前端实时校验密码强度")
public class PublicPasswordPolicyController {

    private final PasswordPolicyService passwordPolicyService;

    @GetMapping("/password-policy")
    @Operation(summary = "获取密码强度策略（无需登录）")
    public PasswordPolicyVO getPolicy() {
        return passwordPolicyService.getPolicy();
    }
}
