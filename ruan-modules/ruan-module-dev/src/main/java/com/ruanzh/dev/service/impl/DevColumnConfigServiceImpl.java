package com.ruanzh.dev.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.dao.DevColumnConfigMapper;
import com.ruanzh.dev.service.DevColumnConfigService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;

import static com.ruanzh.dev.entity.table.DevColumnConfigTableDef.DEV_COLUMN_CONFIG;

/**
 * 开发工具字段配置表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DevColumnConfigServiceImpl  implements DevColumnConfigService{

    private final DevColumnConfigMapper devColumnConfigMapper;

    @Override
    public BaseMapper<DevColumnConfig> getMapper() {
        return devColumnConfigMapper;
    }

    @Override
    public Class<DevColumnConfig> getEntityClass() {
        return DevColumnConfig.class;
    }

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public DevColumnConfig createCheck(DevColumnConfig entity) {
        log.debug("执行创建前检查: {}", entity);
        
        // 1. 验证同一配置下字段名是否重复
        if (entity.getConfigId() != null && entity.getColumnName() != null) {
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .where(DEV_COLUMN_CONFIG.CONFIG_ID.eq(entity.getConfigId()))
                    .and(DEV_COLUMN_CONFIG.COLUMN_NAME.eq(entity.getColumnName()));
            long count = count(queryWrapper);
            if (count > 0) {
                throw new RuntimeException("字段名在当前配置中已存在: " + entity.getColumnName());
            }
        }
        
        // 2. 设置默认值
        if (entity.getFormType() == null || entity.getFormType().trim().isEmpty()) {
            entity.setFormType("input");
        }
        if (entity.getQueryType() == null || entity.getQueryType().trim().isEmpty()) {
            entity.setQueryType("eq");
        }
        if (entity.getIsRequired() == null) entity.setIsRequired(0);
        if (entity.getIsReadonly() == null) entity.setIsReadonly(0);
        if (entity.getIsQueryField() == null) entity.setIsQueryField(0);
        if (entity.getIsListShow() == null) entity.setIsListShow(1);
        if (entity.getIsSortable() == null) entity.setIsSortable(0);
        if (entity.getIsPrimaryKey() == null) entity.setIsPrimaryKey(0);
        if (entity.getSortOrder() == null) entity.setSortOrder(0);
        
        // 3. 根据字段类型设置默认的表单类型
        if ("input".equals(entity.getFormType()) && entity.getColumnType() != null) {
            String columnType = entity.getColumnType().toLowerCase();
            if (columnType.contains("text")) {
                entity.setFormType("textarea");
            } else if (columnType.contains("date")) {
                entity.setFormType("date");
            } else if (columnType.contains("datetime") || columnType.contains("timestamp")) {
                entity.setFormType("datetime");
            } else if (columnType.contains("int") || columnType.contains("decimal")) {
                entity.setFormType("number");
            } else if (columnType.contains("tinyint") && entity.getColumnLength() != null && entity.getColumnLength() == 1) {
                entity.setFormType("switch");
            }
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
    public DevColumnConfig updateCheck(DevColumnConfig entity) {
        log.debug("执行更新前检查: {}", entity);
        
        // 1. 验证同一配置下字段名是否重复（排除自己）
        if (entity.getConfigId() != null && entity.getColumnName() != null && entity.getId() != null) {
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .where(DEV_COLUMN_CONFIG.CONFIG_ID.eq(entity.getConfigId()))
                    .and(DEV_COLUMN_CONFIG.COLUMN_NAME.eq(entity.getColumnName()))
                    .and(DEV_COLUMN_CONFIG.ID.ne(entity.getId()));
            long count = count(queryWrapper);
            if (count > 0) {
                throw new RuntimeException("字段名在当前配置中已存在: " + entity.getColumnName());
            }
        }
        
        // 2. 验证表单类型和验证规则的一致性
        if ("number".equals(entity.getFormType())) {
            // 数字类型的字段不应该有字符长度限制
            if (entity.getMinLength() != null || entity.getMaxLength() != null) {
                log.warn("数字类型字段不应设置字符长度限制，字段: {}", entity.getColumnName());
            }
        } else if ("input".equals(entity.getFormType()) || "textarea".equals(entity.getFormType())) {
            // 文本类型的字段不应该有数值范围限制
            if (entity.getMinValue() != null || entity.getMaxValue() != null) {
                log.warn("文本类型字段不应设置数值范围限制，字段: {}", entity.getColumnName());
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
    public DevColumnConfig deleteCheck(java.io.Serializable id) {
        // TODO: 实现删除前的业务检查逻辑
        // 例如：关联数据检查、权限验证、业务规则验证等
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        DevColumnConfig entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("开发工具字段配置表不存在，无法删除，ID: " + id);
        }
        
        // TODO: 添加具体的业务检查逻辑
        
        return entity;
    }


}
