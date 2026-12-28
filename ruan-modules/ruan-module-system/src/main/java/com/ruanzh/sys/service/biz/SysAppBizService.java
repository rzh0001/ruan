package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.service.SysAppService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.ruanzh.sys.entity.table.SysAppTableDef.SYS_APP;

/**
 * 应用元数据业务服务。
 *
 * <p>应用列表不做权限过滤：`GET /api/system/apps` 返回全部启用且未删除的应用，
 * 前端展示全部应用；进入当前用户无权访问的应用时由 RoutePermissionGuard 显示未授权页面，
 * 后端接口仍由既有权限体系兜底。布局与权限均不保存在 `sys_app`。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysAppBizService {

    private final SysAppService sysAppService;

    /**
     * 查询全部启用且未删除的应用，按 sort_order、id 排序。
     *
     * @return 启用应用列表；无数据返回空列表
     */
    public List<SysApp> listAllEnabledApps() {
        List<SysApp> apps = sysAppService.list(QueryWrapper.create()
                .where(SYS_APP.STATUS.eq(1))
                .and(SYS_APP.DELETED.eq(0))
                .orderBy(SYS_APP.SORT_ORDER.asc(), SYS_APP.ID.asc()));
        return apps == null ? List.of() : apps;
    }
}
