package com.ruanzh.file.service.impl;

import com.mybatisflex.core.logicdelete.LogicDeleteManager;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.mapper.SysFileConfigMapper;
import com.ruanzh.file.mapper.SysFileMapper;
import com.ruanzh.file.storage.FileStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/**
 * 文件记录的物理删除：FileServiceImpl 的 deleteFile（引用计数归零）/ cleanOrphanFiles
 * 必须走 {@code LogicDeleteManager.execWithoutLogicDelete} 显式物理删，
 * 否则处理器注册后 deleteById 会变成 UPDATE deleted=1（软删），破坏「删远端对象 + 彻底删库记录」语义。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FileServiceImplPhysicalDeleteTest {

    @Mock
    private SysFileMapper sysFileMapper;
    @Mock
    private SysFileConfigMapper sysFileConfigMapper;
    @Mock
    private SysFileConfigServiceImpl configService;
    @Mock
    private FileStorage storage;

    private FileServiceImpl service;
    private SysFileConfig config;

    @BeforeEach
    void setUp() {
        when(storage.storageType()).thenReturn("local");
        service = new FileServiceImpl(sysFileMapper, sysFileConfigMapper, configService, List.of(storage));
        config = new SysFileConfig();
        config.setStorageType("local");
        when(configService.getById(any())).thenReturn(config);
        LogicDeleteManager.restoreLogicDelete();
    }

    @AfterEach
    void tearDown() {
        LogicDeleteManager.restoreLogicDelete();
    }

    private SysFile file(UUID id, int refCount) {
        SysFile f = new SysFile();
        f.setId(id);
        f.setFilePath("path/a.txt");
        f.setRefCount(refCount);
        f.setStorageConfigId(UUID.randomUUID());
        return f;
    }

    /** 捕获 deleteById 调用时逻辑删除是否被跳过（跳过态 getLogicDeleteColumn 返回 null）。 */
    private AtomicReference<String> captureDeleteSkipFlag(UUID expectedId) {
        AtomicReference<String> flag = new AtomicReference<>("NOT_CALLED");
        doAnswer(invocation -> {
            flag.set(LogicDeleteManager.getLogicDeleteColumn("deleted"));
            assertEquals(expectedId, invocation.getArgument(0), "应删除预期文件 id");
            return 1;
        }).when(sysFileMapper).deleteById(expectedId);
        return flag;
    }

    @Test
    void deleteFile_refCountZero_physicallyDeletesWithLogicDeleteSkipped() {
        UUID fileId = UUID.randomUUID();
        SysFile f = file(fileId, 1);
        when(sysFileMapper.selectOneById(fileId)).thenReturn(f);
        AtomicReference<String> flag = captureDeleteSkipFlag(fileId);

        service.deleteFile(fileId);

        assertNull(flag.get(),
                "deleteFile 物理删必须经 execWithoutLogicDelete（跳过态 getLogicDeleteColumn 返回 null）");
    }

    @Test
    void cleanOrphanFiles_physicallyDeletesWithLogicDeleteSkipped() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        SysFile f1 = file(id1, 0);
        SysFile f2 = file(id2, 0);
        when(sysFileMapper.selectListByQuery(any())).thenReturn(new ArrayList<>(List.of(f1, f2)));
        AtomicReference<String> flag1 = captureDeleteSkipFlag(id1);
        AtomicReference<String> flag2 = captureDeleteSkipFlag(id2);

        assertEquals(2, service.cleanOrphanFiles());
        assertNull(flag1.get(), "cleanOrphanFiles 物理删必须经 execWithoutLogicDelete");
        assertNull(flag2.get(), "cleanOrphanFiles 物理删必须经 execWithoutLogicDelete");
    }
}
