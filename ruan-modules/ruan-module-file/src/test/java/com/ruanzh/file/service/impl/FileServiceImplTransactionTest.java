package com.ruanzh.file.service.impl;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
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
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 文件删除/清理的远端操作与 DB 事务一致性：失败不删库、提交后才删远端。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FileServiceImplTransactionTest {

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
    private Logger logger;
    private ListAppender<ILoggingEvent> appender;
    private Level originalLevel;

    @BeforeEach
    void setUp() {
        when(storage.storageType()).thenReturn("minio");
        service = new FileServiceImpl(sysFileMapper, sysFileConfigMapper, configService, List.of(storage));
        config = new SysFileConfig();
        config.setStorageType("minio");

        logger = (Logger) LoggerFactory.getLogger(FileServiceImpl.class);
        originalLevel = logger.getLevel();
        logger.setLevel(Level.WARN);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
        appender.stop();
        logger.setLevel(originalLevel);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void cleanOrphanFiles_remoteDeleteFailureKeepsDbRecordAndLogsException() {
        SysFile orphan = file(UUID.randomUUID(), "path/a.txt");
        when(sysFileMapper.selectListByQuery(any())).thenReturn(List.of(orphan));
        when(configService.getById(any())).thenReturn(config);
        doThrow(new RuntimeException("minio down")).when(storage).delete(orphan.getFilePath(), config);

        assertEquals(0, service.cleanOrphanFiles());

        verify(sysFileMapper, never()).deleteById(any());
        assertNotNull(appender.list.stream()
                .filter(event -> event.getFormattedMessage().contains("保留库记录"))
                .filter(event -> event.getThrowableProxy() != null)
                .findFirst()
                .orElse(null), "远端删除失败必须把异常对象打进日志");
    }

    @Test
    void cleanOrphanFiles_remoteDeleteSuccessRemovesDbRecord() {
        SysFile orphan = file(UUID.randomUUID(), "path/a.txt");
        when(sysFileMapper.selectListByQuery(any())).thenReturn(List.of(orphan));
        when(configService.getById(any())).thenReturn(config);
        when(storage.delete(orphan.getFilePath(), config)).thenReturn(true);

        assertEquals(1, service.cleanOrphanFiles());
        verify(sysFileMapper).deleteById(orphan.getId());
    }

    @Test
    void deleteFile_remoteDeleteIsDeferredToAfterCommit() {
        UUID fileId = UUID.randomUUID();
        SysFile file = file(fileId, "path/a.txt");
        when(sysFileMapper.selectOneById(fileId)).thenReturn(file);
        when(configService.getById(any())).thenReturn(config);
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.deleteFile(fileId);

            verify(sysFileMapper).deleteById(fileId);
            verify(storage, never()).delete(anyString(), any());

            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size());
            synchronizations.get(0).afterCommit();
            verify(storage).delete("path/a.txt", config);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void deleteFile_rolledBackTransactionDoesNotDeleteRemoteObject() {
        UUID fileId = UUID.randomUUID();
        SysFile file = file(fileId, "path/a.txt");
        when(sysFileMapper.selectOneById(fileId)).thenReturn(file);
        when(configService.getById(any())).thenReturn(config);
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.deleteFile(fileId);

            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size());
            synchronizations.get(0).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            verify(storage, never()).delete(anyString(), any());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private static SysFile file(UUID id, String path) {
        SysFile file = new SysFile();
        file.setId(id);
        file.setFilePath(path);
        file.setFileName("a.txt");
        file.setRefCount(1);
        file.setStorageConfigId(UUID.randomUUID());
        return file;
    }
}
