package com.ruanzh.dev.service.impl;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.dev.dao.DevColumnConfigMapper;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.service.DevColumnConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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
}