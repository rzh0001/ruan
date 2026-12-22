package com.ruanzh.file.service.impl;
import java.util.UUID;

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
    public Page<UserFileVO> pageByUser(UUID userId, int pageNum, int pageSize, UUID folderId, String fileName, Boolean isFavorite) {
        // deleted = 0 过滤由 MyBatis-Flex 逻辑删除自动追加（BaseEntity.deleted 为逻辑删除列）
        QueryWrapper qw = QueryWrapper.create()
                .where(SYS_USER_FILE.USER_ID.eq(userId));
        if (folderId != null) {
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
    public SysUserFile addUserFile(UUID userId, UUID fileId, UUID folderId, String fileName) {
        SysFile sysFile = fileService.getFileInfo(fileId);
        SysUserFile uf = new SysUserFile();
        uf.setUserId(userId);
        uf.setFileId(fileId);
        uf.setFolderId(folderId);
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
    public void move(FileMoveDto dto, UUID userId) {
        for (UUID fileId : dto.getFileIds()) {
            SysUserFile uf = getOwnedUserFile(fileId, userId);
            uf.setFolderId(dto.getTargetFolderId());
            updateById(uf);
        }
    }

    /**
     * 重命名用户文件
     */
    @Transactional(rollbackFor = Exception.class)
    public void rename(UUID userFileId, String newName, UUID userId) {
        SysUserFile uf = getOwnedUserFile(userFileId, userId);
        uf.setFileName(newName.trim());
        updateById(uf);
    }

    /**
     * 切换收藏
     */
    @Transactional(rollbackFor = Exception.class)
    public void toggleFavorite(UUID userFileId, UUID userId) {
        SysUserFile uf = getOwnedUserFile(userFileId, userId);
        uf.setIsFavorite(!Boolean.TRUE.equals(uf.getIsFavorite()));
        updateById(uf);
    }

    /**
     * 删除用户文件（逻辑删 deleted=1 + delete_time，并触发文件引用计数递减/远端对象删除）
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeUserFile(UUID userFileId, UUID userId) {
        SysUserFile uf = getOwnedUserFile(userFileId, userId);
        // removeById 走 MyBatis-Flex 逻辑删除：UPDATE ... SET deleted = 1, delete_time = <毫秒> WHERE id = ? AND deleted = 0
        removeById(userFileId);
        fileService.deleteFile(uf.getFileId());
    }

    /**
     * 批量删除用户文件
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchRemoveUserFile(List<UUID> userFileIds, UUID userId) {
        for (UUID id : userFileIds) {
            removeUserFile(id, userId);
        }
    }

    public SysUserFile getOwnedUserFile(UUID userFileId, UUID userId) {
        // getById（selectOneById）自动带 deleted = 0：已逻辑删除的文件返回 null → 统一抛"文件记录不存在"
        SysUserFile uf = getById(userFileId);
        if (uf == null || !uf.getUserId().equals(userId)) {
            throw new BusinessException("文件记录不存在");
        }
        return uf;
    }

    /**
     * 通过文件ID查询用户文件关联（deleted = 0 由 MyBatis-Flex 逻辑删除自动追加）
     */
    public SysUserFile getUserFileByFileId(UUID fileId, UUID userId) {
        return getOne(
                QueryWrapper.create()
                        .where(SYS_USER_FILE.FILE_ID.eq(fileId))
                        .and(SYS_USER_FILE.USER_ID.eq(userId)));
    }
}
