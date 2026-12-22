package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.logicdelete.LogicDeleteManager;
import com.ruanzh.sys.dao.SysPasswordHistoryMapper;
import com.ruanzh.sys.entity.SysPasswordHistory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/**
 * 密码历史裁剪的物理删除：pruneHistory 必须走 {@code LogicDeleteManager.execWithoutLogicDelete}
 * 跳过逻辑删除，否则旧密码历史会变成 deleted=1 的软删垃圾行、永久不回收。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysPasswordHistoryServiceImplPhysicalDeleteTest {

    @Mock
    private SysPasswordHistoryMapper mapper;

    private SysPasswordHistoryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysPasswordHistoryServiceImpl();
        ReflectionTestUtils.setField(service, "mapper", mapper);
        LogicDeleteManager.restoreLogicDelete();
    }

    @AfterEach
    void tearDown() {
        LogicDeleteManager.restoreLogicDelete();
    }

    private static SysPasswordHistory history() {
        SysPasswordHistory h = new SysPasswordHistory();
        h.setId(UUID.randomUUID());
        return h;
    }

    @Test
    void pruneHistory_removesViaExecWithoutLogicDelete() {
        SysPasswordHistory h1 = history();
        SysPasswordHistory h2 = history();
        when(mapper.selectListByQuery(any())).thenReturn(new ArrayList<>(List.of(h1, h2)));

        // 在真正 removeByIds → mapper.deleteBatchByIds 调用时捕获逻辑删除是否被跳过
        // （getLogicDeleteColumn 在跳过态返回 null，否则返回传入列名）
        AtomicReference<String> logicDeleteColumnDuringDelete = new AtomicReference<>("NOT_CALLED");
        List<Object> removedIds = new ArrayList<>();
        doAnswer(invocation -> {
            logicDeleteColumnDuringDelete.set(LogicDeleteManager.getLogicDeleteColumn("deleted"));
            Object ids = invocation.getArgument(0);
            if (ids instanceof java.util.Collection<?> c) {
                removedIds.addAll(c);
            }
            return 2;
        }).when(mapper).deleteBatchByIds(anyCollection());

        // keep=0 让查询返回实体后 staleIds 非空（limit/offset 在 mock 下按 selectListByQuery 返回列表）
        service.pruneHistory(UUID.randomUUID(), 1);

        assertNull(logicDeleteColumnDuringDelete.get(),
                "pruneHistory 清理旧密码历史必须经 execWithoutLogicDelete 物理删（跳过态 getLogicDeleteColumn 返回 null）");
        assertEquals(2, removedIds.size(), "应删除查询到的旧历史 id");
    }
}
