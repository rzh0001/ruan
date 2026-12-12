package com.ruanzh.sys.satoken;

import cn.dev33.satoken.stp.StpInterface;
import com.ruanzh.sys.service.PermissionLoadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Sa-Token 权限/角色数据源实现。
 *
 * <p>角色和权限数据统一以「用户实际加载的角色/权限」为唯一来源
 * （来自 {@link PermissionLoadService}，最终落到 sys_role / sys_menu.permission_code）。
 * 这样 {@code @SaCheckPermission} / {@code @SaCheckRole} 才能基于真实数据鉴权，
 * 而不是 Sa-Token 默认的空列表（否则所有授权注解一律 403）。
 *
 * <p>注意：这里直接复用用户权限加载链路（含 Redis 缓存），
 * 权限码为「菜单权限码 ∪ 接口权限码」，角色码为「启用角色的 roleCode」。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SaTokenStpInterface implements StpInterface {

    private final PermissionLoadService permissionLoadService;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        try {
            UUID userId = UUID.fromString(String.valueOf(loginId));
            // 超级管理员放行：返回 Sa-Token 通配符权限 "*"，可放行所有 @SaCheckPermission。
            // 判断是否超管复用现有 loadUserRoles（V1 种子超管角色 roleCode=admin）；
            // 不扩展 PermissionLoadService 接口，避免改动 impl 与调用链。
            List<String> roles = permissionLoadService.loadUserRoles(userId);
            if (roles != null && roles.contains("admin")) {
                return List.of("*");
            }
            Set<String> permissions = permissionLoadService.loadUserPermissions(userId);
            return permissions == null ? new ArrayList<>() : new ArrayList<>(permissions);
        } catch (Exception e) {
            log.error("加载 Sa-Token 用户权限失败: loginId={}", loginId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        try {
            UUID userId = UUID.fromString(String.valueOf(loginId));
            List<String> roles = permissionLoadService.loadUserRoles(userId);
            return roles == null ? new ArrayList<>() : new ArrayList<>(roles);
        } catch (Exception e) {
            log.error("加载 Sa-Token 用户角色失败: loginId={}", loginId, e);
            return new ArrayList<>();
        }
    }
}