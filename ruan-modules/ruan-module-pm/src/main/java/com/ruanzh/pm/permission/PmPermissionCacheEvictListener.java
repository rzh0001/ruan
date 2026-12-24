package com.ruanzh.pm.permission;

import com.ruanzh.sys.event.PermissionCacheEvictEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/**
 * 系统权限/角色/账号变更事件监听：失效 PM 项目域动态权限缓存
 * （{@code (accountId, projectId) → Set<权限码>}）。
 *
 * <p>由 ruan-module-system 在角色权限码变更（{@code SysRolePermissionServiceImpl}）、角色启停/删除
 * （{@code SysRoleServiceImpl}）、账号变更（{@code SysAccountServiceImpl}）、账号角色变更
 * （{@code SysAccountRoleServiceImpl}）后发布 {@link PermissionCacheEvictEvent}；本监听器按事件范围
 * 调用 {@link ProjectPermissionService} 对应的 evict 方法（内部注册 {@code afterCommit}：事务提交后
 * 才真正清缓存，避免「清缓存后、提交前」并发回填旧值；无活动事务时立即清）。</p>
 *
 * <p>清缓存失败只告警（60 秒 TTL 是最大陈旧窗口），不阻塞已提交的业务变更。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PmPermissionCacheEvictListener implements ApplicationListener<PermissionCacheEvictEvent> {

    private final ProjectPermissionService projectPermissionService;

    @Override
    public void onApplicationEvent(PermissionCacheEvictEvent event) {
        if (event == null || event.getScope() == null) {
            return;
        }
        try {
            switch (event.getScope()) {
                case ACCOUNT -> projectPermissionService.evictByAccount(event.getAccountId());
                case ROLE -> projectPermissionService.evictByRole(event.getRoleId());
                case ALL -> projectPermissionService.evictAll();
                default -> {
                    // 无其它范围
                }
            }
        } catch (RuntimeException e) {
            log.warn("[PM 项目权限] 处理权限缓存失效事件失败（忽略，TTL 60s 兜底）: scope={}",
                    event.getScope(), e);
        }
    }
}
