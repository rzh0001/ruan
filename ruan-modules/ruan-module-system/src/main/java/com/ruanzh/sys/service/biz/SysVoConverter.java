package com.ruanzh.sys.service.biz;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.SysDict;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.vo.SysAccountVO;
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
        String deptName = null;
        if (entity.getDeptId() != null) {
            SysDept dept = sysDeptService.getById(entity.getDeptId());
            if (dept != null) {
                deptName = dept.getDeptName();
            }
        }
        String positionName = null;
        if (entity.getPositionId() != null) {
            SysPosition position = sysPositionService.getById(entity.getPositionId());
            if (position != null) {
                positionName = position.getPositionName();
            }
        }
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
                deptName,
                entity.getPositionId(),
                positionName,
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
        String parentLabel = null;
        if (entity.getParentId() != null) {
            SysDictData parent = sysDictDataService.getById(entity.getParentId());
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
        String deptName = null;
        if (entity.getDeptId() != null) {
            SysDept dept = sysDeptService.getById(entity.getDeptId());
            if (dept != null) {
                deptName = dept.getDeptName();
            }
        }
        return new SysPositionVO(
                entity.getId(),
                entity.getPositionName(),
                entity.getPositionCode(),
                entity.getPositionLevel(),
                entity.getDeptId(),
                deptName,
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
        String parentName = null;
        if (entity.getParentId() != null) {
            SysDept parent = sysDeptService.getById(entity.getParentId());
            if (parent != null) {
                parentName = parent.getDeptName();
            }
        }
        String leaderName = null;
        if (entity.getLeaderAccountId() != null) {
            SysAccount leader = sysAccountService.getById(entity.getLeaderAccountId());
            leaderName = resolveAccountName(leader);
        }
        return new SysDeptVO(
                entity.getId(),
                entity.getDeptName(),
                entity.getParentId(),
                parentName,
                entity.getDeptCode(),
                entity.getDeptLevel(),
                entity.getDeptPath(),
                entity.getLeaderAccountId(),
                leaderName,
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
        String parentName = null;
        if (entity.getParentId() != null) {
            SysMenu parent = sysMenuService.getById(entity.getParentId());
            if (parent != null) {
                parentName = parent.getMenuName();
            }
        }
        return new SysMenuVO(
                entity.getId(),
                entity.getMenuName(),
                entity.getMenuCode(),
                entity.getParentId(),
                parentName,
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
