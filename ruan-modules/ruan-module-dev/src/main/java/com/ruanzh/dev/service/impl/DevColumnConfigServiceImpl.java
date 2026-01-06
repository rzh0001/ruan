package com.ruanzh.dev.service.impl;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.dev.dao.DevColumnConfigMapper;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.service.DevColumnConfigService;
import com.ruanzh.util.QueryUtils;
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

    @Override
    public List<DevColumnConfig> getByConfigId(Long configId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(DEV_COLUMN_CONFIG.CONFIG_ID.eq(configId))
                .orderBy(DEV_COLUMN_CONFIG.SORT_ORDER.asc(), DEV_COLUMN_CONFIG.ID.asc());
        
        return devColumnConfigMapper.selectListByQuery(queryWrapper);
    }

    /**
     * 重写分页查询方法，使用自定义排序
     */
    @Override
    public Page<DevColumnConfig> pageWithQuery(Page<DevColumnConfig> page,
                                               Object queryDto) {
        // 使用基类的自动查询条件构建
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, getEntityClass());

        // 自定义排序：按配置ID和排序字段排序，确保同一个表配置的字段按顺序显示
        queryWrapper.orderBy(DEV_COLUMN_CONFIG.CONFIG_ID.asc(), DEV_COLUMN_CONFIG.SORT_ORDER.asc(), DEV_COLUMN_CONFIG.ID.asc());

        return devColumnConfigMapper.paginate(page, queryWrapper);
    }

    /**
     * 重写列表查询方法，使用自定义排序
     */
    @Override
    public List<DevColumnConfig> listWithQuery(Object queryDto) {
        // 使用基类的自动查询条件构建
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, getEntityClass());

        // 自定义排序：按配置ID和排序字段排序，确保同一个表配置的字段按顺序显示
        queryWrapper.orderBy(DEV_COLUMN_CONFIG.CONFIG_ID.asc(), DEV_COLUMN_CONFIG.SORT_ORDER.asc(), DEV_COLUMN_CONFIG.ID.asc());

        return devColumnConfigMapper.selectListByQuery(queryWrapper);
    }
}