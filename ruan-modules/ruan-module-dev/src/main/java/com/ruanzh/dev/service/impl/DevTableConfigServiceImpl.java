package com.ruanzh.dev.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.dao.DevTableConfigMapper;
import com.ruanzh.dev.service.DevTableConfigService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;

import static com.ruanzh.dev.entity.table.DevTableConfigTableDef.DEV_TABLE_CONFIG;

/**
 * 开发工具表配置表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DevTableConfigServiceImpl  implements DevTableConfigService{

    private final DevTableConfigMapper devTableConfigMapper;

    @Override
    public BaseMapper<DevTableConfig> getMapper() {
        return devTableConfigMapper;
    }

    @Override
    public Class<DevTableConfig> getEntityClass() {
        return DevTableConfig.class;
    }

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public DevTableConfig createCheck(DevTableConfig entity) {
        log.debug("执行创建前检查: {}", entity);
        
        // 1. 验证表名是否已存在
        if (entity.getTableName() != null) {
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .where(DEV_TABLE_CONFIG.TABLE_NAME.eq(entity.getTableName()));
            long count = count(queryWrapper);
            if (count > 0) {
                throw new RuntimeException("表名已存在: " + entity.getTableName());
            }
        }
        
        // 2. 设置默认值
        if (entity.getGenEntity() == null) entity.setGenEntity(1);
        if (entity.getGenController() == null) entity.setGenController(1);
        if (entity.getGenService() == null) entity.setGenService(1);
        if (entity.getGenMapper() == null) entity.setGenMapper(1);
        if (entity.getGenDto() == null) entity.setGenDto(1);
        if (entity.getGenVo() == null) entity.setGenVo(1);
        if (entity.getGenFrontend() == null) entity.setGenFrontend(1);
        if (entity.getIsTreeStructure() == null) entity.setIsTreeStructure(0);
        if (entity.getConfigStatus() == null) entity.setConfigStatus(0);
        
        // 3. 设置默认作者
        if (entity.getAuthor() == null || entity.getAuthor().trim().isEmpty()) {
            entity.setAuthor("ruanzh");
        }
        
        return entity;
    }

    /**
     * 更新前检查
     * 子类可以重写此方法实现更新前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public DevTableConfig updateCheck(DevTableConfig entity) {
        log.debug("执行更新前检查: {}", entity);
        
        // 1. 验证表名是否与其他记录重复（排除自己）
        if (entity.getTableName() != null && entity.getId() != null) {
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .where(DEV_TABLE_CONFIG.TABLE_NAME.eq(entity.getTableName()))
                    .and(DEV_TABLE_CONFIG.ID.ne(entity.getId()));
            long count = count(queryWrapper);
            if (count > 0) {
                throw new RuntimeException("表名已存在: " + entity.getTableName());
            }
        }
        
        // 2. 验证树形结构配置的完整性
        if (entity.getIsTreeStructure() != null && entity.getIsTreeStructure() == 1) {
            if (entity.getParentIdField() == null || entity.getParentIdField().trim().isEmpty()) {
                throw new RuntimeException("树形结构必须配置父ID字段");
            }
            if (entity.getTreeNameField() == null || entity.getTreeNameField().trim().isEmpty()) {
                throw new RuntimeException("树形结构必须配置名称字段");
            }
        }
        
        return entity;
    }

    /**
     * 删除前检查
     * 子类可以重写此方法实现删除前的业务检查
     * 
     * @param id 实体ID
     * @return 要删除的实体（用于删除后处理）
     * @throws RuntimeException 当实体不存在或不允许删除时抛出异常
     */
    @Override
    public DevTableConfig deleteCheck(java.io.Serializable id) {
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        DevTableConfig entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("开发工具表配置表不存在，无法删除，ID: " + id);
        }
        
        // 检查是否有关联的字段配置
        // 注意：由于外键约束设置了CASCADE删除，这里只是记录日志
        log.info("删除表配置将同时删除关联的字段配置，表名: {}", entity.getTableName());
        
        return entity;
    }

    // ========== 重写状态管理方法以适配configStatus字段 ==========

    /**
     * 启用配置（设置configStatus为1）
     */
    @Override
    public boolean enable(java.io.Serializable id) {
        return updateChain()
                .set("configStatus", 1)
                .eq("id", id)
                .update();
    }

    /**
     * 禁用配置（设置configStatus为0）
     */
    @Override
    public boolean disable(java.io.Serializable id) {
        return updateChain()
                .set("configStatus", 0)
                .eq("id", id)
                .update();
    }

    /**
     * 切换配置状态
     */
    @Override
    public boolean toggleStatus(java.io.Serializable id) {
        DevTableConfig config = getById(id);
        if (config == null) {
            return false;
        }
        
        Integer currentStatus = config.getConfigStatus();
        Integer newStatus = (currentStatus == 1) ? 0 : 1;
        
        return updateChain()
                .set("configStatus", newStatus)
                .eq("id", id)
                .update();
    }

    /**
     * 完成配置（设置为已完成状态）
     */
    public boolean completeConfig(java.io.Serializable id) {
        return enable(id);
    }

    /**
     * 设为草稿（设置为草稿状态）
     */
    public boolean draftConfig(java.io.Serializable id) {
        return disable(id);
    }


}
