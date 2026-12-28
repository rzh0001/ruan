package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysAppMapper;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.service.SysAppService;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

import static com.ruanzh.sys.entity.table.SysAppTableDef.SYS_APP;
import static com.ruanzh.sys.entity.table.SysMenuTableDef.SYS_MENU;

/**
 * 应用元数据服务实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysAppServiceImpl extends BaseServiceImpl<SysAppMapper, SysApp> implements SysAppService {

    private static final Pattern PATH_PATTERN = Pattern.compile("^/([A-Za-z0-9_-]+(/[A-Za-z0-9_-]+)*)?$");

    private final SysMenuMapper sysMenuMapper;

    @Override
    public SysApp getEnabledByCode(String appCode) {
        if (appCode == null || appCode.isBlank()) {
            return null;
        }
        return getFirst(QueryWrapper.create()
                .where(SYS_APP.APP_CODE.eq(appCode.trim()))
                .and(SYS_APP.STATUS.eq(1)));
    }

    @Override
    public SysApp createCheck(SysApp entity) {
        validateApp(entity, null);
        return entity;
    }

    @Override
    public SysApp updateCheck(SysApp entity) {
        if (entity == null || entity.getId() == null) {
            throw new BusinessException("应用不存在");
        }
        SysApp existing = getById(entity.getId());
        if (existing == null) {
            throw new BusinessException("应用不存在");
        }
        validateApp(entity, entity.getId());
        return entity;
    }

    @Override
    public SysApp deleteCheck(Serializable id) {
        SysApp entity = super.deleteCheck(id);
        ensureNoMenus(List.of(entity.getId()));
        return entity;
    }

    @Override
    public List<SysApp> batchDeleteCheck(List<? extends Serializable> ids) {
        List<SysApp> entities = super.batchDeleteCheck(ids);
        ensureNoMenus(entities.stream().map(SysApp::getId).filter(Objects::nonNull).toList());
        return entities;
    }

    private void validateApp(SysApp entity, UUID selfId) {
        if (entity == null) {
            throw new BusinessException("应用不能为空");
        }
        String appCode = trimToNull(entity.getAppCode());
        if (appCode == null) {
            throw new BusinessException("应用编码不能为空");
        }
        String appName = trimToNull(entity.getAppName());
        if (appName == null) {
            throw new BusinessException("应用名称不能为空");
        }
        String basePath = normalizeAndValidatePath(entity.getBasePath(), "路径前缀");
        String defaultPath = normalizeAndValidatePath(entity.getDefaultPath(), "默认落地页");
        if (!isUnderBasePath(defaultPath, basePath)) {
            throw new BusinessException("默认落地页必须位于路径前缀下");
        }

        QueryWrapper codeQuery = QueryWrapper.create().where(SYS_APP.APP_CODE.eq(appCode));
        if (selfId != null) {
            codeQuery.and(SYS_APP.ID.ne(selfId));
        }
        if (getMapper().selectCountByQuery(codeQuery) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "应用编码已存在");
        }

        List<SysApp> others = getMapper().selectListByQuery(QueryWrapper.create());
        if (others != null) {
            for (SysApp other : others) {
                if (other == null || other.getId() == null || other.getId().equals(selfId)) {
                    continue;
                }
                String otherBase = trimToNull(other.getBasePath());
                if (otherBase == null) {
                    continue;
                }
                if (basePathsOverlap(basePath, otherBase)) {
                    throw new BusinessException(ErrorCode.CONFLICT,
                            "路径前缀与已有应用冲突: " + otherBase);
                }
            }
        }

        entity.setAppCode(appCode);
        entity.setAppName(appName);
        entity.setIcon(trimToNull(entity.getIcon()));
        entity.setBasePath(basePath);
        entity.setDefaultPath(defaultPath);
    }

    private void ensureNoMenus(List<UUID> appIds) {
        if (appIds == null || appIds.isEmpty()) {
            return;
        }
        long menuCount = sysMenuMapper.selectCountByQuery(QueryWrapper.create()
                .where(SYS_MENU.APP_ID.in(appIds)));
        if (menuCount > 0) {
            throw new BusinessException("应用下存在菜单，禁止删除，请先迁移或删除菜单");
        }
    }

    private String normalizeAndValidatePath(String raw, String label) {
        String path = trimToNull(raw);
        if (path == null) {
            throw new BusinessException(label + "不能为空");
        }
        if (!PATH_PATTERN.matcher(path).matches()) {
            throw new BusinessException(label + "格式非法：只允许以 / 开头的路径段（字母、数字、下划线、连字符），"
                    + "不得包含末尾斜杠、连续斜杠、查询串或片段");
        }
        return path;
    }

    private boolean isUnderBasePath(String defaultPath, String basePath) {
        if ("/".equals(basePath)) {
            return defaultPath.startsWith("/");
        }
        return defaultPath.equals(basePath) || defaultPath.startsWith(basePath + "/");
    }

    /**
     * 非根路径不能相等或互为路径段前缀（/pm 与 /pmx 不冲突，/pm 与 /pm/sub 冲突）。
     * 根路径 / 是兜底应用（ruan-admin），允许与其它应用并存。
     */
    private boolean basePathsOverlap(String first, String second) {
        if ("/".equals(first) || "/".equals(second)) {
            return first.equals(second);
        }
        return first.equals(second) || first.startsWith(second + "/") || second.startsWith(first + "/");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
