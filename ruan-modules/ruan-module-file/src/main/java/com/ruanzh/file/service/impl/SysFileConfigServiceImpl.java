package com.ruanzh.file.service.impl;

import com.ruanzh.util.PageUtils;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.file.entity.SysFileConfig;
import com.ruanzh.file.entity.dto.FileConfigQueryDto;
import com.ruanzh.file.mapper.SysFileConfigMapper;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;
import java.util.List;

import static com.ruanzh.file.entity.table.SysFileConfigTableDef.SYS_FILE_CONFIG;

/**
 * 文件存储配置 服务层实现
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysFileConfigServiceImpl extends BaseServiceImpl<SysFileConfigMapper, SysFileConfig> {

    /**
     * “清旧默认 + 写新配置”两步必须同事务：任一步失败都回滚，
     * 避免失败后库里零默认配置；同时把并发下的清标记窗口收进同一写事务。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysFileConfig createEntity(SysFileConfig entity) {
        return super.createEntity(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysFileConfig updateEntity(SysFileConfig entity) {
        return super.updateEntity(entity);
    }

    @Override
    public SysFileConfig createCheck(SysFileConfig entity) {
        log.debug("执行创建前检查: {}", entity);
        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            clearDefaultFlagExcept(null);
        }
        return entity;
    }

    @Override
    public SysFileConfig updateCheck(SysFileConfig entity) {
        log.debug("执行更新前检查: {}", entity);
        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            // 更新的就是当前默认配置时跳过清标记，避免自己清掉自己后写回失败导致零默认
            clearDefaultFlagExcept(entity.getId());
        }
        return entity;
    }

    @Override
    public SysFileConfig deleteCheck(java.io.Serializable id) {
        log.debug("执行删除前检查: id={}", id);

        SysFileConfig entity = getById(id);
        if (entity == null) {
            throw new BusinessException("配置不存在，无法删除，ID: " + id);
        }
        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            throw new BusinessException("默认配置不能删除");
        }
        return entity;
    }

    /**
     * 分页查询存储配置
     */
    public Page<SysFileConfig> page(FileConfigQueryDto dto) {
        QueryWrapper qw = QueryWrapper.create()
                .from(SYS_FILE_CONFIG)
                .orderBy(SYS_FILE_CONFIG.IS_DEFAULT.desc(), SYS_FILE_CONFIG.ID.desc());
        if (dto.getConfigName() != null && !dto.getConfigName().isBlank()) {
            qw.where(SYS_FILE_CONFIG.CONFIG_NAME.like(dto.getConfigName()));
        }
        if (dto.getStorageType() != null && !dto.getStorageType().isBlank()) {
            qw.where(SYS_FILE_CONFIG.STORAGE_TYPE.eq(dto.getStorageType()));
        }
        if (dto.getStatus() != null) {
            qw.where(SYS_FILE_CONFIG.STATUS.eq(dto.getStatus()));
        }
        return page(PageUtils.of(dto.getPageNum(), dto.getPageSize()), qw);
    }

    /**
     * 查询所有启用的存储配置，按是否默认降序、配置名称升序排列。
     *
     * @return 启用的存储配置列表
     */
    public List<SysFileConfig> listEnabled() {
        return list(QueryWrapper.create()
                .from(SYS_FILE_CONFIG)
                .where(SYS_FILE_CONFIG.STATUS.eq(1))
                .orderBy(SYS_FILE_CONFIG.IS_DEFAULT.desc(), SYS_FILE_CONFIG.CONFIG_NAME.asc()));
    }

    private void clearDefaultFlagExcept(UUID keepId) {
        SysFileConfig currentDefault = getOne(
                QueryWrapper.create().where(SYS_FILE_CONFIG.IS_DEFAULT.eq(true)));
        if (currentDefault != null && !Objects.equals(currentDefault.getId(), keepId)) {
            currentDefault.setIsDefault(false);
            updateById(currentDefault);
        }
    }
}
