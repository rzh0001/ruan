package com.ruanzh.pm.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PmAccountNameResolverTest {

    @Mock
    private SysAccountMapper sysAccountMapper;

    @InjectMocks
    private PmAccountNameResolver resolver;

    @Test
    void namesOf_prefersNicknameThenRealNameThenLoginName() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        UUID id3 = UUID.randomUUID();
        SysAccount a1 = account(id1, "老八", "阮", "bot_laoba");
        SysAccount a2 = account(id2, "  ", "张三", "bot_zhangsan");
        SysAccount a3 = account(id3, null, null, "bot_reviewer");
        when(sysAccountMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(a1, a2, a3));

        Map<UUID, String> names = resolver.namesOf(java.util.Arrays.asList(id1, id2, id3, null));

        assertEquals(3, names.size());
        assertEquals("老八", names.get(id1));
        assertEquals("张三", names.get(id2));
        assertEquals("bot_reviewer", names.get(id3));
    }

    @Test
    void namesOf_binaryUuidColumnUsesParameterizedUnhex() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        when(sysAccountMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());

        resolver.namesOf(List.of(id1, id2));

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysAccountMapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL();
        String hex1 = id1.toString().replace("-", "");
        String hex2 = id2.toString().replace("-", "");
        assertTrue(sql.contains("UNHEX('" + hex1 + "')"), sql);
        assertTrue(sql.contains("UNHEX('" + hex2 + "')"), sql);
        assertFalse(sql.contains(id1.toString()), "SQL 不应内联带横线的 UUID 字面量: " + sql);
        assertFalse(sql.contains(id2.toString()), "SQL 不应内联带横线的 UUID 字面量: " + sql);
    }

    @Test
    void namesOf_runsAsInternalQuery() {
        UUID id = UUID.randomUUID();
        when(sysAccountMapper.selectListByQuery(any(QueryWrapper.class))).thenAnswer(inv -> {
            assertTrue(SystemContext.isInternalQuery());
            return List.of(account(id, "总助", null, "bot_zongzhi"));
        });

        assertEquals("总助", resolver.nameOf(id));
        assertFalse(SystemContext.isInternalQuery());
    }

    @Test
    void namesOf_emptyInput_skipsQuery() {
        assertTrue(resolver.namesOf(List.of()).isEmpty());
        assertTrue(resolver.nameOf(null) == null);
        verify(sysAccountMapper, never()).selectListByQuery(any(QueryWrapper.class));
    }

    private static SysAccount account(UUID id, String nickname, String realName, String loginName) {
        SysAccount account = new SysAccount();
        account.setId(id);
        account.setNickname(nickname);
        account.setRealName(realName);
        account.setLoginName(loginName);
        return account;
    }
}
