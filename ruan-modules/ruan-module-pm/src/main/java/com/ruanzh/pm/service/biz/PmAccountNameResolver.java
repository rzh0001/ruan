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
        String idIn = ids.stream()
                .map(id -> "UNHEX(REPLACE('" + id + "','-',''))")
                .collect(Collectors.joining(", "));
        List<SysAccount> accounts = SystemContext.callAsInternal(() -> sysAccountMapper.selectListByQuery(
                QueryWrapper.create()
                        .select(SYS_ACCOUNT.ID, SYS_ACCOUNT.NICKNAME, SYS_ACCOUNT.REAL_NAME, SYS_ACCOUNT.LOGIN_NAME)
                        .where("id IN (" + idIn + ")")));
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

    private static String firstNonBlank(String... values) {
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
