package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;

@Component
@RequiredArgsConstructor
public class PmAccountNameResolver {

    private final SysAccountMapper sysAccountMapper;

    /**
     * 批量解析账户展示名（昵称优先，空则真实姓名、登录名）。
     *
     * <p>查询使用 {@code UNHEX(?)} 参数占位符对齐 {@code sys_account.id} 的 {@code binary(16)} 列，
     * 入参为 {@code UUID}，以 32 位十六进制字符串通过占位符传入，不拼接 SQL 字面量。查询在内部上下文执行
     * 以绕过部门数据权限，只取昵称/真实姓名/登录名；调用方必须先完成业务权限校验，禁止把本方法用于未鉴权的账户探测。</p>
     */
    public Map<UUID, String> namesOf(Collection<UUID> accountIds) {
        Map<UUID, String> names = new HashMap<>();
        if (accountIds == null || accountIds.isEmpty()) {
            return names;
        }
        Set<UUID> ids = new LinkedHashSet<>();
        for (UUID id : accountIds) {
            if (id != null) {
                ids.add(id);
            }
        }
        if (ids.isEmpty()) {
            return names;
        }
        String placeholders = ids.stream().map(id -> "UNHEX(?)").collect(Collectors.joining(", "));
        Object[] hexIds = ids.stream().map(id -> id.toString().replace("-", "")).toArray();
        List<SysAccount> accounts = SystemContext.callAsInternal(() -> sysAccountMapper.selectListByQuery(
                QueryWrapper.create()
                        .select(SYS_ACCOUNT.ID, SYS_ACCOUNT.NICKNAME, SYS_ACCOUNT.REAL_NAME, SYS_ACCOUNT.LOGIN_NAME)
                        .where("id IN (" + placeholders + ")", hexIds)));
        if (accounts != null) {
            for (SysAccount account : accounts) {
                if (account == null || account.getId() == null) {
                    continue;
                }
                String displayName = firstNonBlank(account.getNickname(), account.getRealName(),
                        account.getLoginName());
                if (displayName != null) {
                    names.put(account.getId(), displayName);
                }
            }
        }
        return names;
    }

    public String nameOf(UUID accountId) {
        if (accountId == null) {
            return null;
        }
        return namesOf(List.of(accountId)).get(accountId);
    }

    /** 取首个非空白展示名（昵称 → 真实姓名 → 登录名），全部为空时返回 null。 */
    static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
