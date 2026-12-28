package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.dao.SysAccountMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ProdBotSeedGuard}：生产库存在测试 bot 账号时 fail-fast。
 */
@ExtendWith(MockitoExtension.class)
class ProdBotSeedGuardTest {

    @Mock
    private SysAccountMapper sysAccountMapper;

    @Test
    void prodWithBotSeedFailsFast() {
        when(sysAccountMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(5L);
        ProdBotSeedGuard guard = new ProdBotSeedGuard(sysAccountMapper);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> guard.run(null));

        assertTrue(error.getMessage().contains("V2__bot_init.sql"));
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysAccountMapper).selectCountByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("login_name"), sql);
        assertTrue(sql.contains("in"), sql);
    }

    @Test
    void prodWithoutBotSeedStartsNormally() {
        when(sysAccountMapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        ProdBotSeedGuard guard = new ProdBotSeedGuard(sysAccountMapper);

        assertDoesNotThrow(() -> guard.run(null));
    }
}
