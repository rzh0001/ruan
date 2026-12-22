package com.ruanzh.file.service.impl;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.logicdelete.LogicDeleteManager;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.file.entity.SysFile;
import com.mybatisflex.core.paginate.Page;
import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.entity.dto.FileQueryDto;
import com.ruanzh.file.entity.dto.PendingUpload;
import com.ruanzh.file.mapper.SysFileConfigMapper;
import com.ruanzh.file.mapper.SysFileMapper;
import com.ruanzh.file.service.FileService;
import com.ruanzh.file.storage.FileStorage;
import com.ruanzh.web.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.ruanzh.file.entity.table.SysFileTableDef.SYS_FILE;
import static com.ruanzh.file.entity.table.SysFileConfigTableDef.SYS_FILE_CONFIG;

@Service
public class FileServiceImpl implements FileService {

    private static final Logger log = LoggerFactory.getLogger(FileServiceImpl.class);

    private final SysFileMapper sysFileMapper;
    private final SysFileConfigMapper sysFileConfigMapper;
    private final SysFileConfigServiceImpl configService;
    private final Map<String, FileStorage> storageMap;

    public FileServiceImpl(SysFileMapper sysFileMapper,
                           SysFileConfigMapper sysFileConfigMapper,
                           SysFileConfigServiceImpl configService,
                           List<FileStorage> storageList) {
        this.sysFileMapper = sysFileMapper;
        this.sysFileConfigMapper = sysFileConfigMapper;
        this.configService = configService;
        this.storageMap = storageList.stream()
                .collect(Collectors.toMap(FileStorage::storageType, Function.identity()));
    }

    /**
     * 只做校验、MD5 去重和对象存储上传（网络 I/O），不写 DB、不带事务。
     * DB 记录由事务编排层统一提交，避免数据库连接被网络 I/O 长时间占用。
     */
    @Override
    public PendingUpload prepareUpload(MultipartFile file, UUID configId, String customPath) {
        if (file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }

        SysFileConfig config = resolveConfig(configId);
        String originalName = file.getOriginalFilename();
        String extension = extractExtension(originalName);
        String mimeType = file.getContentType();
        long fileSize = file.getSize();

        // 文件类型和大小校验
        validateFile(fileSize, extension, config);

        try {
            byte[] fileBytes = file.getBytes();
            String md5 = computeMd5(fileBytes);

            // MD5 去重：已存在同 MD5 文件则复用，不需要再次上传对象
            SysFile existing = findByMd5(md5);
            if (existing != null) {
                log.debug("MD5 命中，复用已有文件: {}", existing.getFilePath());
                return new PendingUpload(originalName, existing.getFilePath(), mimeType, fileSize, md5,
                        extension, config, existing.getUrl(), existing, false);
            }

            String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String uniqueName = UUID.randomUUID().toString().replace("-", "");
            String relativePath = (customPath != null ? customPath : datePath) + "/" + uniqueName + "." + extension;

            FileStorage storage = getStorage(config.getStorageType());
            String url = storage.upload(file.getInputStream(), relativePath, config);
            return new PendingUpload(originalName, relativePath, mimeType, fileSize, md5, extension,
                    config, url, null, true);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            // 对外只返回通用文案，不把底层异常（可能含服务器内部路径）回显给调用方；细节进日志
            log.error("文件上传失败: {}", originalName, e);
            throw new BusinessException("文件上传失败");
        }
    }

    @Override
    public InputStream download(UUID fileId) {
        SysFile sysFile = getFileInfo(fileId);
        SysFileConfig config = configService.getById(sysFile.getStorageConfigId());
        if (config == null) {
            throw new BusinessException("存储配置不存在");
        }
        FileStorage storage = getStorage(config.getStorageType());
        return storage.download(sysFile.getFilePath(), config);
    }

    @Override
    public SysFile getFileInfo(UUID fileId) {
        SysFile sysFile = sysFileMapper.selectOneById(fileId);
        if (sysFile == null) {
            throw new BusinessException("文件不存在");
        }
        return sysFile;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFile(UUID fileId) {
        SysFile sysFile = getFileInfo(fileId);
        int newRef = sysFile.getRefCount() - 1;
        sysFile.setRefCount(Math.max(0, newRef));
        sysFileMapper.update(sysFile);

        if (newRef <= 0) {
            SysFileConfig config = configService.getById(sysFile.getStorageConfigId());
            final String path = sysFile.getFilePath();
            if (config != null) {
                FileStorage storage = getStorage(config.getStorageType());
                // 远端删除必须在 DB 提交后执行：DB 回滚时绝不能先删对象，否则留下无记录的孤儿引用
                deleteRemoteAfterCommit(() -> {
                    try {
                        storage.delete(path, config);
                    } catch (Exception e) {
                        // 已提交无法回滚，记录完整堆栈由运维/清理任务补偿
                        log.error("删除远端文件失败: id={}, path={}", fileId, path, e);
                    }
                });
            }
            // 明确物理删（文件记录 + 远端对象生命周期绑定）：execWithoutLogicDelete 跳过逻辑删除，避免变成 UPDATE deleted=1
            LogicDeleteManager.execWithoutLogicDelete(() -> sysFileMapper.deleteById(fileId));
            log.info("文件物理删除: id={}, path={}", fileId, path);
        } else {
            log.debug("引用计数减1: id={}, ref={}", fileId, newRef);
        }
    }

    /** 有事务时提交后再删远端；无事务上下文（如单元测试）直接执行。 */
    private void deleteRemoteAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<UUID> fileIds) {
        // 外层事务保证整批一致；即使 this 调用绕过 deleteFile 的代理，DB 操作仍加入本事务
        fileIds.forEach(this::deleteFile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementRef(UUID fileId) {
        SysFile sysFile = sysFileMapper.selectOneById(fileId);
        if (sysFile != null) {
            sysFile.setRefCount(sysFile.getRefCount() + 1);
            sysFileMapper.update(sysFile);
        }
    }

    @Override
    public SysFile findByMd5(String md5) {
        return sysFileMapper.selectOneByQuery(
                QueryWrapper.create().where(SYS_FILE.FILE_MD5.eq(md5)));
    }

    @Override
    public Page<SysFile> page(FileQueryDto dto) {
        QueryWrapper qw = QueryWrapper.create()
                .from(SYS_FILE)
                .orderBy(SYS_FILE.ID.desc());
        if (dto.getFileName() != null && !dto.getFileName().isBlank()) {
            qw.where(SYS_FILE.FILE_NAME.like(dto.getFileName()));
        }
        if (dto.getExtension() != null && !dto.getExtension().isBlank()) {
            qw.where(SYS_FILE.EXTENSION.eq(dto.getExtension()));
        }
        if (dto.getStorageConfigId() != null) {
            qw.where(SYS_FILE.STORAGE_CONFIG_ID.eq(dto.getStorageConfigId()));
        }
        return sysFileMapper.paginate(PageUtils.of(dto.getPageNum(), dto.getPageSize()), qw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cleanOrphanFiles() {
        List<SysFile> orphans = sysFileMapper.selectListByQuery(
                QueryWrapper.create().where(SYS_FILE.REF_COUNT.le(0)));
        int cleaned = 0;
        for (SysFile f : orphans) {
            try {
                SysFileConfig config = configService.getById(f.getStorageConfigId());
                if (config == null) {
                    log.warn("清理孤立文件跳过：存储配置不存在, id={}, path={}", f.getId(), f.getFilePath());
                    continue;
                }
                // 先删远端，成功才删库记录；远端失败必须保留库记录以便重试
                getStorage(config.getStorageType()).delete(f.getFilePath(), config);
                // 清理孤立文件必须物理删库记录（execWithoutLogicDelete 跳过逻辑删除）
                LogicDeleteManager.execWithoutLogicDelete(() -> sysFileMapper.deleteById(f.getId()));
                cleaned++;
            } catch (Exception e) {
                log.warn("清理孤立文件失败，保留库记录: id={}, path={}", f.getId(), f.getFilePath(), e);
            }
        }
        log.info("清理孤立文件: {} 个", cleaned);
        return cleaned;
    }

    private SysFileConfig resolveConfig(UUID configId) {
        if (configId != null) {
            SysFileConfig config = configService.getById(configId);
            if (config != null && config.getStatus() == 1) {
                return config;
            }
            throw new BusinessException("存储配置不存在或已禁用");
        }
        SysFileConfig defaultConfig = sysFileConfigMapper.selectOneByQuery(
                QueryWrapper.create()
                        .from(SYS_FILE_CONFIG)
                        .where(SYS_FILE_CONFIG.IS_DEFAULT.eq(true))
                        .and(SYS_FILE_CONFIG.STATUS.eq(1)));
        if (defaultConfig != null) {
            return defaultConfig;
        }
        throw new BusinessException("无可用存储配置，请联系管理员");
    }

    private FileStorage getStorage(String storageType) {
        FileStorage storage = storageMap.get(storageType);
        if (storage == null) {
            throw new BusinessException("不支持的存储类型: " + storageType);
        }
        return storage;
    }

    private void validateFile(long fileSize, String extension, SysFileConfig config) {
        if (config.getMaxFileSize() > 0 && fileSize > config.getMaxFileSize()) {
            throw new BusinessException("文件大小超过限制: " + config.getMaxFileSize() + " 字节");
        }
        if (config.getAllowedExtensions() != null && !config.getAllowedExtensions().isBlank()) {
            boolean allowed = false;
            for (String ext : config.getAllowedExtensions().split(",")) {
                if (ext.trim().equalsIgnoreCase(extension)) {
                    allowed = true;
                    break;
                }
            }
            if (!allowed) {
                throw new BusinessException("不支持的文件类型: " + extension);
            }
        }
    }

    private String extractExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) return "bin";
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }

    private String computeMd5(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(data);
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new RuntimeException("MD5 计算失败", e);
        }
    }
}
