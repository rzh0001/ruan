package com.ruanzh.file.service.impl;
import java.util.UUID;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.file.entity.SysFileFolder;
import com.ruanzh.file.mapper.SysFileFolderMapper;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.ruanzh.file.entity.table.SysFileFolderTableDef.SYS_FILE_FOLDER;

/**
 * 用户文件文件夹 服务层实现
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysFileFolderServiceImpl extends BaseServiceImpl<SysFileFolderMapper, SysFileFolder> {

    @Override
    public SysFileFolder createCheck(SysFileFolder entity) {
        log.debug("执行创建前检查: {}", entity);
        if (entity.getName() == null || entity.getName().isBlank()) {
            throw new BusinessException("文件夹名称不能为空");
        }
        if (entity.getName().length() > 100) {
            throw new BusinessException("文件夹名称不能超过100个字符");
        }
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        if (entity.getParentId() == null) {
            entity.setParentId(null);
        }
        return entity;
    }

    @Override
    public SysFileFolder deleteCheck(java.io.Serializable id) {
        log.debug("执行删除前检查: id={}", id);
        SysFileFolder entity = getById(id);
        if (entity == null) {
            throw new BusinessException("文件夹不存在，无法删除，ID: " + id);
        }
        return entity;
    }

    public List<SysFileFolder> listByUser(UUID userId) {
        return list(
                QueryWrapper.create()
                        .where(SYS_FILE_FOLDER.USER_ID.eq(userId))
                        .orderBy(SYS_FILE_FOLDER.SORT_ORDER.asc(), SYS_FILE_FOLDER.ID.asc()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void rename(UUID id, String name, UUID userId) {
        SysFileFolder folder = getOwnedFolder(id, userId);
        folder.setName(name.trim());
        updateById(folder);
    }

    private SysFileFolder getOwnedFolder(UUID id, UUID userId) {
        SysFileFolder folder = getById(id);
        if (folder == null || !folder.getUserId().equals(userId)) {
            throw new BusinessException("文件夹不存在");
        }
        return folder;
    }
}
