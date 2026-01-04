package com.ruanzh.dev.service.impl;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.dev.dao.DevColumnConfigMapper;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.dto.DevColumnConfigQueryDto;
import com.ruanzh.dev.service.DevColumnConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.ruanzh.dev.entity.table.DevColumnConfigTableDef.DEV_COLUMN_CONFIG;

/**
 * 开发工具字段配置表 服务实现层
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DevColumnConfigServiceImpl implements DevColumnConfigService {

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
     * 重写分页查询方法，按ID排序
     */
    @Override
    public Page<DevColumnConfig> pageWithQuery(Page<DevColumnConfig> page, Object queryDto) {
        DevColumnConfigQueryDto dto = (DevColumnConfigQueryDto) queryDto;
        QueryWrapper queryWrapper = QueryWrapper.create();
        
        // 构建查询条件
        if (dto.getConfigId() != null) {
            queryWrapper.and(DEV_COLUMN_CONFIG.CONFIG_ID.eq(dto.getConfigId()));
        }
        if (dto.getColumnName() != null && !dto.getColumnName().trim().isEmpty()) {
            queryWrapper.and(DEV_COLUMN_CONFIG.COLUMN_NAME.like(dto.getColumnName()));
        }
        if (dto.getJavaFieldName() != null && !dto.getJavaFieldName().trim().isEmpty()) {
            queryWrapper.and(DEV_COLUMN_CONFIG.JAVA_FIELD_NAME.like(dto.getJavaFieldName()));
        }
        if (dto.getFieldLabel() != null && !dto.getFieldLabel().trim().isEmpty()) {
            queryWrapper.and(DEV_COLUMN_CONFIG.FIELD_LABEL.like(dto.getFieldLabel()));
        }
        if (dto.getFormType() != null && !dto.getFormType().trim().isEmpty()) {
            queryWrapper.and(DEV_COLUMN_CONFIG.FORM_TYPE.eq(dto.getFormType()));
        }
        if (dto.getIsRequired() != null) {
            queryWrapper.and(DEV_COLUMN_CONFIG.IS_REQUIRED.eq(dto.getIsRequired()));
        }
        if (dto.getIsQueryField() != null) {
            queryWrapper.and(DEV_COLUMN_CONFIG.IS_QUERY_FIELD.eq(dto.getIsQueryField()));
        }
        if (dto.getIsListShow() != null) {
            queryWrapper.and(DEV_COLUMN_CONFIG.IS_LIST_SHOW.eq(dto.getIsListShow()));
        }
        
        // 按ID排序
        queryWrapper.orderBy(DEV_COLUMN_CONFIG.ID.asc());
        
        return devColumnConfigMapper.paginate(page, queryWrapper);
    }

    /**
     * 重写列表查询方法，按ID排序
     */
    @Override
    public List<DevColumnConfig> listWithQuery(Object queryDto) {
        DevColumnConfigQueryDto dto = (DevColumnConfigQueryDto) queryDto;
        QueryWrapper queryWrapper = QueryWrapper.create();
        
        // 构建查询条件
        if (dto.getConfigId() != null) {
            queryWrapper.and(DEV_COLUMN_CONFIG.CONFIG_ID.eq(dto.getConfigId()));
        }
        if (dto.getColumnName() != null && !dto.getColumnName().trim().isEmpty()) {
            queryWrapper.and(DEV_COLUMN_CONFIG.COLUMN_NAME.like(dto.getColumnName()));
        }
        if (dto.getJavaFieldName() != null && !dto.getJavaFieldName().trim().isEmpty()) {
            queryWrapper.and(DEV_COLUMN_CONFIG.JAVA_FIELD_NAME.like(dto.getJavaFieldName()));
        }
        if (dto.getFieldLabel() != null && !dto.getFieldLabel().trim().isEmpty()) {
            queryWrapper.and(DEV_COLUMN_CONFIG.FIELD_LABEL.like(dto.getFieldLabel()));
        }
        if (dto.getFormType() != null && !dto.getFormType().trim().isEmpty()) {
            queryWrapper.and(DEV_COLUMN_CONFIG.FORM_TYPE.eq(dto.getFormType()));
        }
        if (dto.getIsRequired() != null) {
            queryWrapper.and(DEV_COLUMN_CONFIG.IS_REQUIRED.eq(dto.getIsRequired()));
        }
        if (dto.getIsQueryField() != null) {
            queryWrapper.and(DEV_COLUMN_CONFIG.IS_QUERY_FIELD.eq(dto.getIsQueryField()));
        }
        if (dto.getIsListShow() != null) {
            queryWrapper.and(DEV_COLUMN_CONFIG.IS_LIST_SHOW.eq(dto.getIsListShow()));
        }
        
        // 按ID排序
        queryWrapper.orderBy(DEV_COLUMN_CONFIG.ID.asc());
        
        return devColumnConfigMapper.selectListByQuery(queryWrapper);
    }
}