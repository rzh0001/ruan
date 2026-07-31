package com.ruanzh.file.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.file.entity.SysFile;
import com.mybatisflex.core.paginate.Page;
import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.entity.dto.FileQueryDto;
import com.ruanzh.file.entity.vo.FileUploadVO;
import com.ruanzh.file.mapper.SysFileConfigMapper;
import com.ruanzh.file.mapper.SysFileMapper;
import com.ruanzh.file.service.FileService;
import com.ruanzh.file.storage.FileStorage;
import com.ruanzh.web.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileUploadVO upload(MultipartFile file, Long configId) {
        return upload(file, configId, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileUploadVO upload(MultipartFile file, Long configId, String customPath) {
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
            // 计算 MD5
            byte[] fileBytes = file.getBytes();
            String md5 = computeMd5(fileBytes);

            // MD5 去重：已存在同 MD5 文件则直接返回
            SysFile existing = findByMd5(md5);
            if (existing != null) {
                incrementRef(existing.getId());
                log.debug("MD5 命中，复用已有文件: {}", existing.getFilePath());
                return toVO(existing);
            }

            // 生成存储路径: yyyy/MM/dd/uuid.ext
            String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String uniqueName = UUID.randomUUID().toString().replace("-", "");
            String relativePath = (customPath != null ? customPath : datePath) + "/" + uniqueName + "." + extension;

            // 选择存储策略
            FileStorage storage = getStorage(config.getStorageType());
            String url = storage.upload(file.getInputStream(), relativePath, config);

            // 保存文件记录
            SysFile sysFile = new SysFile();
            sysFile.setFileName(originalName);
            sysFile.setFilePath(relativePath);
            sysFile.setFileSize(fileSize);
            sysFile.setFileMd5(md5);
            sysFile.setMimeType(mimeType);
            sysFile.setExtension(extension);
            sysFile.setStorageConfigId(config.getId());
            sysFile.setUrl(url != null ? url : relativePath);
            sysFile.setRefCount(1);
            sysFile.setIsPublic(false);
            sysFileMapper.insert(sysFile);

            log.info("文件上传成功: id={}, name={}, size={}", sysFile.getId(), originalName, fileSize);
            return toVO(sysFile);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("文件上传失败: {}", originalName, e);
            throw new BusinessException("文件上传失败: " + e.getMessage());
        }
    }

    @Override
    public InputStream download(Long fileId) {
        SysFile sysFile = getFileInfo(fileId);
        SysFileConfig config = configService.getById(sysFile.getStorageConfigId());
        if (config == null) {
            throw new BusinessException("存储配置不存在");
        }
        FileStorage storage = getStorage(config.getStorageType());
        return storage.download(sysFile.getFilePath(), config);
    }

    @Override
    public SysFile getFileInfo(Long fileId) {
        SysFile sysFile = sysFileMapper.selectOneById(fileId);
        if (sysFile == null) {
            throw new BusinessException("文件不存在");
        }
        return sysFile;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFile(Long fileId) {
        SysFile sysFile = getFileInfo(fileId);
        int newRef = sysFile.getRefCount() - 1;
        sysFile.setRefCount(Math.max(0, newRef));
        sysFileMapper.update(sysFile);

        if (newRef <= 0) {
            SysFileConfig config = configService.getById(sysFile.getStorageConfigId());
            if (config != null) {
                FileStorage storage = getStorage(config.getStorageType());
                storage.delete(sysFile.getFilePath(), config);
            }
            sysFileMapper.deleteById(fileId);
            log.info("文件物理删除: id={}, path={}", fileId, sysFile.getFilePath());
        } else {
            log.debug("引用计数减1: id={}, ref={}", fileId, newRef);
        }
    }

    @Override
    public void batchDelete(List<Long> fileIds) {
        fileIds.forEach(this::deleteFile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementRef(Long fileId) {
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
        return sysFileMapper.paginate(dto.getPageNum(), dto.getPageSize(), qw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cleanOrphanFiles() {
        List<SysFile> orphans = sysFileMapper.selectListByQuery(
                QueryWrapper.create().where(SYS_FILE.REF_COUNT.le(0)));
        for (SysFile f : orphans) {
            try {
                SysFileConfig config = configService.getById(f.getStorageConfigId());
                if (config != null) {
                    getStorage(config.getStorageType()).delete(f.getFilePath(), config);
                }
            } catch (Exception e) {
                log.warn("清理孤立文件失败: id={}, path={}", f.getId(), f.getFilePath());
            }
            sysFileMapper.deleteById(f.getId());
        }
        log.info("清理孤立文件: {} 个", orphans.size());
        return orphans.size();
    }

    private SysFileConfig resolveConfig(Long configId) {
        if (configId != null) {
            SysFileConfig config = configService.getById(configId);
            if (config != null && config.getStatus() == 1) {
                return config;
            }
            throw new BusinessException("存储配置不存在或已禁用");
        }
        // 取默认配置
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

    private FileUploadVO toVO(SysFile sysFile) {
        FileUploadVO vo = new FileUploadVO();
        vo.setFileId(sysFile.getId());
        vo.setFileName(sysFile.getFileName());
        vo.setFileSize(sysFile.getFileSize());
        vo.setMimeType(sysFile.getMimeType());
        vo.setExtension(sysFile.getExtension());
        vo.setUrl(sysFile.getUrl());
        vo.setFileMd5(sysFile.getFileMd5());
        return vo;
    }
}
