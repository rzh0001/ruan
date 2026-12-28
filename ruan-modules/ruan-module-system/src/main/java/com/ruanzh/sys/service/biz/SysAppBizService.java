package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.service.SysAppService;
import com.ruanzh.util.SaTokenUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.sys.entity.table.SysAppTableDef.SYS_APP;
import static com.ruanzh.sys.entity.table.SysMenuTableDef.SYS_MENU;
import static com.mybatisflex.core.query.QueryMethods.column;

/**
 * 应用可见性业务服务。
 *
 * <p>应用元数据不保存权限字段，可见性完全由统一权限模型推导：
 * 超级管理员可见全部启用应用；普通用户可见其授权菜单所属的应用，
 * 或应用下可见菜单的 permission_code 命中其权限集合的应用。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysAppBizService {

    private final SysAppService sysAppService;
    private final SysMenuMapper sysMenuMapper;
    private final SysRoleMapper sysRoleMapper;

    /**
     * 查询当前登录用户可见的启用应用。
     *
     * @return 按 sort_order、id 排序的可见应用列表；无登录态 fail-closed 返回空列表
     */
    public List<SysApp> listVisibleApps() {
        LoginAccount account = currentLoginAccount();
        if (account == null) {
            return List.of();
        }
        List<SysApp> apps = sysAppService.list(QueryWrapper.create()
                .where(SYS_APP.STATUS.eq(1))
                .orderBy(SYS_APP.SORT_ORDER.asc(), SYS_APP.ID.asc()));
        if (apps == null || apps.isEmpty()) {
            return List.of();
        }
        if (isSuperAdmin(account)) {
            return apps;
        }
        Set<UUID> visibleAppIds = new HashSet<>();
        UUID accountId = account.getId();
        if (accountId != null) {
            List<SysMenu> authorizedMenus = sysRoleMapper.selectAccountMenus(accountId);
            if (authorizedMenus != null) {
                for (SysMenu menu : authorizedMenus) {
                    if (menu != null && menu.getAppId() != null && isVisible(menu)) {
                        visibleAppIds.add(menu.getAppId());
                    }
                }
            }
        }
        Set<String> permissions = account.getPermissions();
        if (permissions != null && !permissions.isEmpty()) {
            List<UUID> appIds = apps.stream()
                    .map(SysApp::getId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
            if (!appIds.isEmpty()) {
                List<SysMenu> appMenus = sysMenuMapper.selectListByQuery(QueryWrapper.create()
                        .where(SYS_MENU.APP_ID.in(appIds))
                        .and(SYS_MENU.IS_HIDDEN.eq(0).or(SYS_MENU.IS_HIDDEN.isNull()))
                        .and(column("status").eq(1).or(column("status").isNull())));
                if (appMenus != null) {
                    for (SysMenu menu : appMenus) {
                        if (menu != null && menu.getAppId() != null
                                && menu.getPermissionCode() != null
                                && !menu.getPermissionCode().isBlank()
                                && permissions.contains(menu.getPermissionCode().trim())) {
                            visibleAppIds.add(menu.getAppId());
                        }
                    }
                }
            }
        }
        return apps.stream()
                .filter(app -> app.getId() != null && visibleAppIds.contains(app.getId()))
                .toList();
    }

    private LoginAccount currentLoginAccount() {
        try {
            return SaTokenUtils.getLoginAccount();
        } catch (Exception e) {
            log.warn("读取当前登录账户失败，应用可见性按未登录处理", e);
            return null;
        }
    }

    private boolean isSuperAdmin(LoginAccount account) {
        return account.isSuperAdmin() || account.hasRole("admin");
    }

    private boolean isVisible(SysMenu menu) {
        return menu.getIsHidden() == null || menu.getIsHidden() != 1;
    }
}
