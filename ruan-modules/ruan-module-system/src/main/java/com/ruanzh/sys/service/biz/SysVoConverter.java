package com.ruanzh.sys.service.biz;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.SysDict;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.vo.SysAccountVO;
import com.ruanzh.sys.entity.vo.SysAppVO;
import com.ruanzh.sys.entity.vo.SysConfigVO;
import com.ruanzh.sys.entity.vo.SysDeptVO;
import com.ruanzh.sys.entity.vo.SysDictDataVO;
import com.ruanzh.sys.entity.vo.SysDictVO;
import com.ruanzh.sys.entity.vo.SysMenuVO;
import com.ruanzh.sys.entity.vo.SysPositionVO;
import com.ruanzh.sys.entity.vo.SysRoleVO;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.sys.service.SysDictDataService;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.sys.service.SysPositionService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 系统管理模块实体 -> VO 转换器。
 * <p>
 * 负责把实体的 ID 外键解析为可读名称，并阻止敏感/冗余字段被序列化到 JSON。
 * 所有 getById 查询均做 null 安全处理。
 * <p>
 * 列表/分页转换一律走批量方法（{@code to*VOList} / {@code to*VOPage}）：先收集本页所有外键
 * 一次 {@code listByIds} 建 Map，再逐行组装，避免每行点查（N+1）。单条转换（创建/更新/详情）
 * 仍按单实体解析。
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
@RequiredArgsConstructor
public class SysVoConverter {

    private final SysDeptService sysDeptService;
    private final SysPositionService sysPositionService;
    private final SysAccountService sysAccountService;
    private final SysMenuService sysMenuService;
    private final SysDictDataService sysDictDataService;

    // ------------------------------------------------------------------
    // 单实体转换
    // ------------------------------------------------------------------

    public SysAccountVO toAccountVO(SysAccount entity) {
        if (entity == null) {
            return null;
        }
        Map<UUID, SysDept> deptMap = entity.getDeptId() == null
                ? Collections.emptyMap()
                : mapById(sysDeptService.listByIds(Collections.singletonList(entity.getDeptId())), SysDept::getId);
        Map<UUID, SysPosition> positionMap = entity.getPositionId() == null
                ? Collections.emptyMap()
                : mapById(sysPositionService.listByIds(Collections.singletonList(entity.getPositionId())), SysPosition::getId);
        return buildAccountVO(entity, deptMap, positionMap);
    }

    /**
     * 批量转换账户列表：本页所有 deptId/positionId 各一次 listByIds（N+1 消除）。
     */
    public List<SysAccountVO> toAccountVOList(List<SysAccount> entities) {
        if (entities == null) {
            return null;
        }
        if (entities.isEmpty()) {
            return new ArrayList<>();
        }
        Set<UUID> deptIds = collectIds(entities, SysAccount::getDeptId);
        Set<UUID> positionIds = collectIds(entities, SysAccount::getPositionId);
        Map<UUID, SysDept> deptMap = deptIds.isEmpty()
                ? Collections.emptyMap()
                : mapById(sysDeptService.listByIds(deptIds), SysDept::getId);
        Map<UUID, SysPosition> positionMap = positionIds.isEmpty()
                ? Collections.emptyMap()
                : mapById(sysPositionService.listByIds(positionIds), SysPosition::getId);
        List<SysAccountVO> result = new ArrayList<>(entities.size());
        for (SysAccount entity : entities) {
            result.add(buildAccountVO(entity, deptMap, positionMap));
        }
        return result;
    }

    public Page<SysAccountVO> toAccountVOPage(Page<SysAccount> page) {
        return batchPage(page, this::toAccountVOList);
    }

    private SysAccountVO buildAccountVO(SysAccount entity,
                                        Map<UUID, SysDept> deptMap,
                                        Map<UUID, SysPosition> positionMap) {
        SysDept dept = entity.getDeptId() == null ? null : deptMap.get(entity.getDeptId());
        SysPosition position = entity.getPositionId() == null ? null : positionMap.get(entity.getPositionId());
        return new SysAccountVO(
                entity.getId(),
                entity.getLoginName(),
                entity.getAccountType(),
                entity.getNickname(),
                entity.getMobile(),
                entity.getEmail(),
                entity.getAvatar(),
                entity.getDataScope(),
                entity.getStatus(),
                entity.getRemark(),
                entity.getActivationExpired(),
                entity.getActivationDate(),
                entity.getDeptId(),
                dept == null ? null : dept.getDeptName(),
                entity.getPositionId(),
                position == null ? null : position.getPositionName(),
                entity.getRealName(),
                entity.getIsDeptLeader(),
                entity.getCreated(),
                entity.getUpdated(),
                entity.getVersion()
        );
    }

    public SysConfigVO toConfigVO(SysConfig entity) {
        if (entity == null) {
            return null;
        }
        return new SysConfigVO(
                entity.getId(),
                entity.getConfigName(),
                entity.getConfigKey(),
                entity.getConfigValue(),
                entity.getRemark(),
                entity.getCreated(),
                entity.getUpdated(),
                entity.getVersion()
        );
    }

    public SysDictVO toDictVO(SysDict entity) {
        if (entity == null) {
            return null;
        }
        return new SysDictVO(
                entity.getId(),
                entity.getDictName(),
                entity.getDictCode(),
                entity.getDescription(),
                entity.getCreated(),
                entity.getUpdated(),
                entity.getVersion()
        );
    }

    public SysDictDataVO toDictDataVO(SysDictData entity) {
        if (entity == null) {
            return null;
        }
        Map<UUID, SysDictData> parentMap = entity.getParentId() == null
                ? Collections.emptyMap()
                : mapById(sysDictDataService.listByIds(Collections.singletonList(entity.getParentId())),
                        SysDictData::getId);
        return buildDictDataVO(entity, parentMap);
    }

    /**
     * 批量转换字典数据列表：本页所有 parentId 一次 listByIds。
     */
    public List<SysDictDataVO> toDictDataVOList(List<SysDictData> entities) {
        if (entities == null) {
            return null;
        }
        if (entities.isEmpty()) {
            return new ArrayList<>();
        }
        Set<UUID> parentIds = collectIds(entities, SysDictData::getParentId);
        Map<UUID, SysDictData> parentMap = parentIds.isEmpty()
                ? Collections.emptyMap()
                : mapById(sysDictDataService.listByIds(parentIds), SysDictData::getId);
        List<SysDictDataVO> result = new ArrayList<>(entities.size());
        for (SysDictData entity : entities) {
            result.add(buildDictDataVO(entity, parentMap));
        }
        return result;
    }

    public Page<SysDictDataVO> toDictDataVOPage(Page<SysDictData> page) {
        return batchPage(page, this::toDictDataVOList);
    }

    private SysDictDataVO buildDictDataVO(SysDictData entity, Map<UUID, SysDictData> parentMap) {
        String parentLabel = null;
        if (entity.getParentId() != null) {
            SysDictData parent = parentMap.get(entity.getParentId());
            if (parent != null) {
                parentLabel = parent.getDictLabel();
            }
        }
        if (parentLabel == null) {
            // 顶级节点或父节点不存在时，以自身标签作为回退值
            parentLabel = entity.getDictLabel();
        }
        return new SysDictDataVO(
                entity.getId(),
                entity.getDictCode(),
                entity.getDictLabel(),
                entity.getDictValue(),
                entity.getParentId(),
                parentLabel,
                entity.getSortOrder(),
                entity.getTagColor(),
                entity.getRemark(),
                entity.getCreated(),
                entity.getUpdated(),
                entity.getVersion()
        );
    }

    public SysPositionVO toPositionVO(SysPosition entity) {
        if (entity == null) {
            return null;
        }
        Map<UUID, SysDept> deptMap = entity.getDeptId() == null
                ? Collections.emptyMap()
                : mapById(sysDeptService.listByIds(Collections.singletonList(entity.getDeptId())), SysDept::getId);
        return buildPositionVO(entity, deptMap);
    }

    /**
     * 批量转换职位列表：本页所有 deptId 一次 listByIds。
     */
    public List<SysPositionVO> toPositionVOList(List<SysPosition> entities) {
        if (entities == null) {
            return null;
        }
        if (entities.isEmpty()) {
            return new ArrayList<>();
        }
        Set<UUID> deptIds = collectIds(entities, SysPosition::getDeptId);
        Map<UUID, SysDept> deptMap = deptIds.isEmpty()
                ? Collections.emptyMap()
                : mapById(sysDeptService.listByIds(deptIds), SysDept::getId);
        List<SysPositionVO> result = new ArrayList<>(entities.size());
        for (SysPosition entity : entities) {
            result.add(buildPositionVO(entity, deptMap));
        }
        return result;
    }

    public Page<SysPositionVO> toPositionVOPage(Page<SysPosition> page) {
        return batchPage(page, this::toPositionVOList);
    }

    private SysPositionVO buildPositionVO(SysPosition entity, Map<UUID, SysDept> deptMap) {
        SysDept dept = entity.getDeptId() == null ? null : deptMap.get(entity.getDeptId());
        return new SysPositionVO(
                entity.getId(),
                entity.getPositionName(),
                entity.getPositionCode(),
                entity.getPositionLevel(),
                entity.getDeptId(),
                dept == null ? null : dept.getDeptName(),
                entity.getDataScope(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getCreated(),
                entity.getUpdated(),
                entity.getVersion()
        );
    }

    public SysRoleVO toRoleVO(SysRole entity) {
        if (entity == null) {
            return null;
        }
        return new SysRoleVO(
                entity.getId(),
                entity.getRoleName(),
                entity.getRoleCode(),
                entity.getScope(),
                entity.getDescription(),
                entity.getDataScope(),
                entity.getStatus(),
                entity.getSortOrder(),
                entity.getCreated(),
                entity.getUpdated(),
                entity.getVersion()
        );
    }

    public SysDeptVO toDeptVO(SysDept entity) {
        if (entity == null) {
            return null;
        }
        Map<UUID, SysDept> parentMap = entity.getParentId() == null
                ? Collections.emptyMap()
                : mapById(sysDeptService.listByIds(Collections.singletonList(entity.getParentId())), SysDept::getId);
        Map<UUID, SysAccount> leaderMap = entity.getLeaderAccountId() == null
                ? Collections.emptyMap()
                : mapById(sysAccountService.listByIds(Collections.singletonList(entity.getLeaderAccountId())),
                        SysAccount::getId);
        return buildDeptVO(entity, parentMap, leaderMap);
    }

    /**
     * 批量转换部门列表：本页所有 parentId/leaderAccountId 各一次 listByIds（N+1 消除）。
     */
    public List<SysDeptVO> toDeptVOList(List<SysDept> entities) {
        if (entities == null) {
            return null;
        }
        if (entities.isEmpty()) {
            return new ArrayList<>();
        }
        Set<UUID> parentIds = collectIds(entities, SysDept::getParentId);
        Set<UUID> leaderIds = collectIds(entities, SysDept::getLeaderAccountId);
        Map<UUID, SysDept> parentMap = parentIds.isEmpty()
                ? Collections.emptyMap()
                : mapById(sysDeptService.listByIds(parentIds), SysDept::getId);
        Map<UUID, SysAccount> leaderMap = leaderIds.isEmpty()
                ? Collections.emptyMap()
                : mapById(sysAccountService.listByIds(leaderIds), SysAccount::getId);
        List<SysDeptVO> result = new ArrayList<>(entities.size());
        for (SysDept entity : entities) {
            result.add(buildDeptVO(entity, parentMap, leaderMap));
        }
        return result;
    }

    public Page<SysDeptVO> toDeptVOPage(Page<SysDept> page) {
        return batchPage(page, this::toDeptVOList);
    }

    private SysDeptVO buildDeptVO(SysDept entity,
                                  Map<UUID, SysDept> parentMap,
                                  Map<UUID, SysAccount> leaderMap) {
        SysDept parent = entity.getParentId() == null ? null : parentMap.get(entity.getParentId());
        SysAccount leader = entity.getLeaderAccountId() == null
                ? null : leaderMap.get(entity.getLeaderAccountId());
        return new SysDeptVO(
                entity.getId(),
                entity.getDeptName(),
                entity.getParentId(),
                parent == null ? null : parent.getDeptName(),
                entity.getDeptCode(),
                entity.getDeptLevel(),
                entity.getDeptPath(),
                entity.getLeaderAccountId(),
                resolveAccountName(leader),
                entity.getPhone(),
                entity.getEmail(),
                entity.getStatus(),
                entity.getSortOrder(),
                entity.getCreated(),
                entity.getUpdated(),
                entity.getVersion()
        );
    }

    public SysMenuVO toMenuVO(SysMenu entity) {
        if (entity == null) {
            return null;
        }
        Map<UUID, SysMenu> parentMap = entity.getParentId() == null
                ? Collections.emptyMap()
                : mapById(sysMenuService.listByIds(Collections.singletonList(entity.getParentId())), SysMenu::getId);
        return buildMenuVO(entity, parentMap);
    }

    /**
     * 批量转换菜单列表：本页所有 parentId 一次 listByIds（N+1 消除）。
     */
    public List<SysMenuVO> toMenuVOList(List<SysMenu> entities) {
        if (entities == null) {
            return null;
        }
        if (entities.isEmpty()) {
            return new ArrayList<>();
        }
        Set<UUID> parentIds = collectIds(entities, SysMenu::getParentId);
        Map<UUID, SysMenu> parentMap = parentIds.isEmpty()
                ? Collections.emptyMap()
                : mapById(sysMenuService.listByIds(parentIds), SysMenu::getId);
        List<SysMenuVO> result = new ArrayList<>(entities.size());
        for (SysMenu entity : entities) {
            result.add(buildMenuVO(entity, parentMap));
        }
        return result;
    }

    public Page<SysMenuVO> toMenuVOPage(Page<SysMenu> page) {
        return batchPage(page, this::toMenuVOList);
    }

    private SysMenuVO buildMenuVO(SysMenu entity, Map<UUID, SysMenu> parentMap) {
        SysMenu parent = entity.getParentId() == null ? null : parentMap.get(entity.getParentId());
        return new SysMenuVO(
                entity.getId(),
                entity.getAppId(),
                entity.getMenuName(),
                entity.getMenuCode(),
                entity.getParentId(),
                parent == null ? null : parent.getMenuName(),
                entity.getMenuType(),
                entity.getPath(),
                entity.getComponent(),
                entity.getRedirect(),
                entity.getIcon(),
                entity.getTitle(),
                entity.getIsHidden(),
                entity.getIsCache(),
                entity.getIsAffix(),
                entity.getPermissionCode(),
                entity.getSortOrder(),
                entity.getCreated(),
                entity.getUpdated(),
                entity.getVersion()
        );
    }

    // ------------------------------------------------------------------
    // 应用元数据
    // ------------------------------------------------------------------

    public SysAppVO toAppVO(SysApp entity) {
        if (entity == null) {
            return null;
        }
        return new SysAppVO(
                entity.getId(),
                entity.getAppCode(),
                entity.getAppName(),
                entity.getIcon(),
                entity.getBasePath(),
                entity.getDefaultPath(),
                entity.getSortOrder(),
                entity.getStatus(),
                entity.getCreated(),
                entity.getUpdated(),
                entity.getVersion()
        );
    }

    public List<SysAppVO> toAppVOList(List<SysApp> entities) {
        if (entities == null) {
            return null;
        }
        List<SysAppVO> result = new ArrayList<>(entities.size());
        for (SysApp entity : entities) {
            result.add(toAppVO(entity));
        }
        return result;
    }

    public Page<SysAppVO> toAppVOPage(Page<SysApp> page) {
        return batchPage(page, this::toAppVOList);
    }

    // ------------------------------------------------------------------
    // 通用分页 / 列表转换（保留分页元数据）
    // ------------------------------------------------------------------

    /**
     * 将实体分页转换为 VO 分页，保留 pageNumber、pageSize、totalRow（及派生 totalPage）。
     */
    public <E, V> Page<V> toPage(Page<E> page, Function<? super E, ? extends V> converter) {
        if (page == null) {
            return null;
        }
        List<V> records = page.getRecords() == null
                ? Collections.emptyList()
                : page.getRecords().stream().map(converter).collect(Collectors.toList());
        return new Page<>(records, page.getPageNumber(), page.getPageSize(), page.getTotalRow());
    }

    /**
     * 将实体列表转换为 VO 列表。
     */
    public <E, V> List<V> toList(List<E> list, Function<? super E, ? extends V> converter) {
        if (list == null) {
            return null;
        }
        return list.stream().map(converter).collect(Collectors.toList());
    }

    /**
     * 批量分页转换：把整页记录交给批量转换函数（一次 listByIds），保留分页元数据。
     */
    private <E, V> Page<V> batchPage(Page<E> page, Function<List<E>, List<V>> batchConverter) {
        if (page == null) {
            return null;
        }
        List<V> records = batchConverter.apply(page.getRecords() == null
                ? Collections.emptyList() : page.getRecords());
        return new Page<>(records == null ? Collections.emptyList() : records,
                page.getPageNumber(), page.getPageSize(), page.getTotalRow());
    }

    /** 收集实体列表中非 null 的 ID（去重、保序，便于一次 IN 查询）。 */
    private static <T> Set<UUID> collectIds(List<T> entities, Function<T, UUID> idExtractor) {
        Set<UUID> ids = new LinkedHashSet<>();
        for (T entity : entities) {
            if (entity == null) {
                continue;
            }
            UUID id = idExtractor.apply(entity);
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    /** 按主键建 Map；批量查询结果可能含 null/重复，做空安全处理。 */
    private static <T> Map<UUID, T> mapById(Collection<T> list, Function<T, UUID> idExtractor) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<UUID, T> map = new HashMap<>(list.size());
        for (T item : list) {
            if (item == null) {
                continue;
            }
            UUID id = idExtractor.apply(item);
            if (id != null) {
                map.putIfAbsent(id, item);
            }
        }
        return map;
    }

    /**
     * 账户显示名称回退链：nickname -> realName -> loginName。
     */
    static String resolveAccountName(SysAccount account) {
        if (account == null) {
            return null;
        }
        if (account.getNickname() != null && !account.getNickname().trim().isEmpty()) {
            return account.getNickname();
        }
        if (account.getRealName() != null && !account.getRealName().trim().isEmpty()) {
            return account.getRealName();
        }
        return account.getLoginName();
    }
}
