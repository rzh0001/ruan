package com.ruanzh.file.service.impl;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.file.entity.SysFile;
import com.ruanzh.file.entity.SysUserFile;
import com.ruanzh.file.entity.dto.FileMoveDto;
import com.ruanzh.file.entity.vo.UserFileVO;
import com.ruanzh.file.mapper.SysUserFileMapper;
import com.ruanzh.file.service.FileService;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static com.ruanzh.file.entity.table.SysUserFileTableDef.SYS_USER_FILE;

/**
 * 用户文件关联 服务层实现
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysUserFileServiceImpl extends BaseServiceImpl<SysUserFileMapper, SysUserFile> {

    private final FileService fileService;

    public SysUserFileServiceImpl(FileService fileService) {
        this.fileService = fileService;
    }

    /**
     * 用户文件分页列表
     */
    public Page<UserFileVO> pageByUser(Long userId, int pageNum, int pageSize, Long folderId, String fileName, Boolean isFavorite) {
        QueryWrapper qw = QueryWrapper.create()
                .where(SYS_USER_FILE.USER_ID.eq(userId))
                .and(SYS_USER_FILE.DELETED_AT.isNull());
        if (folderId != null && folderId > 0) {
            qw.and(SYS_USER_FILE.FOLDER_ID.eq(folderId));
        }
        if (fileName != null && !fileName.isBlank()) {
            qw.and(SYS_USER_FILE.FILE_NAME.like(fileName));
        }
        if (isFavorite != null && isFavorite) {
            qw.and(SYS_USER_FILE.IS_FAVORITE.eq(true));
        }
        qw.orderBy(SYS_USER_FILE.IS_FAVORITE.desc(), SYS_USER_FILE.ID.desc());

        Page<SysUserFile> ufPage = page(new Page<>(pageNum, pageSize), qw);
        List<UserFileVO> voList = ufPage.getRecords().stream().map(uf -> {
            SysFile f = fileService.getFileInfo(uf.getFileId());
            UserFileVO vo = new UserFileVO();
            vo.setUserFileId(uf.getId());
            vo.setFileId(uf.getFileId());
            vo.setFolderId(uf.getFolderId());
            vo.setFileName(uf.getFileName());
            vo.setFileSize(f.getFileSize());
            vo.setExtension(f.getExtension());
            vo.setMimeType(f.getMimeType());
            vo.setIsFavorite(uf.getIsFavorite());
            vo.setIsPublic(f.getIsPublic());
            vo.setCreated(uf.getCreated());
            return vo;
        }).toList();

        return new Page<>(voList, pageNum, pageSize, ufPage.getTotalRow());
    }

    /**
     * 用户添加文件关联（上传后调用）
     */
    @Transactional(rollbackFor = Exception.class)
    public SysUserFile addUserFile(Long userId, Long fileId, Long folderId, String fileName) {
        SysFile sysFile = fileService.getFileInfo(fileId);
        SysUserFile uf = new SysUserFile();
        uf.setUserId(userId);
        uf.setFileId(fileId);
        uf.setFolderId(folderId != null ? folderId : 0L);
        uf.setFileName(fileName != null ? fileName : sysFile.getFileName());
        uf.setIsFavorite(false);
        save(uf);
        fileService.incrementRef(fileId);
        return uf;
    }

    /**
     * 移动文件到文件夹
     */
    @Transactional(rollbackFor = Exception.class)
    public void move(FileMoveDto dto, Long userId) {
        for (Long fileId : dto.getFileIds()) {
            SysUserFile uf = getOwnedUserFile(fileId, userId);
            uf.setFolderId(dto.getTargetFolderId() != null ? dto.getTargetFolderId() : 0L);
            updateById(uf);
        }
    }

    /**
     * 重命名用户文件
     */
    @Transactional(rollbackFor = Exception.class)
    public void rename(Long userFileId, String newName, Long userId) {
        SysUserFile uf = getOwnedUserFile(userFileId, userId);
        uf.setFileName(newName.trim());
        updateById(uf);
    }

    /**
     * 切换收藏
     */
    @Transactional(rollbackFor = Exception.class)
    public void toggleFavorite(Long userFileId, Long userId) {
        SysUserFile uf = getOwnedUserFile(userFileId, userId);
        uf.setIsFavorite(!Boolean.TRUE.equals(uf.getIsFavorite()));
        updateById(uf);
    }

    /**
     * 软删除用户文件
     */
    @Transactional(rollbackFor = Exception.class)
    public void softDelete(Long userFileId, Long userId) {
        SysUserFile uf = getOwnedUserFile(userFileId, userId);
        uf.setDeletedAt(LocalDateTime.now());
        updateById(uf);
        fileService.deleteFile(uf.getFileId());
    }

    /**
     * 批量软删除
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchSoftDelete(List<Long> userFileIds, Long userId) {
        for (Long id : userFileIds) {
            softDelete(id, userId);
        }
    }

    public SysUserFile getOwnedUserFile(Long userFileId, Long userId) {
        SysUserFile uf = getById(userFileId);
        if (uf == null || !uf.getUserId().equals(userId)) {
            throw new BusinessException("文件记录不存在");
        }
        return uf;
    }

    /**
     * 通过文件ID查询用户文件关联
     */
    public SysUserFile getUserFileByFileId(Long fileId, Long userId) {
        return getOne(
                QueryWrapper.create()
                        .where(SYS_USER_FILE.FILE_ID.eq(fileId))
                        .and(SYS_USER_FILE.USER_ID.eq(userId))
                        .and(SYS_USER_FILE.DELETED_AT.isNull()));
    }
}
