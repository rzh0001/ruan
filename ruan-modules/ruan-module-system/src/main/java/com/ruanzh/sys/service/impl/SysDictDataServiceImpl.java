package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.dao.SysDictDataMapper;
import com.ruanzh.sys.service.SysDictDataService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.mybatisflex.core.BaseMapper;

/**
 * 字典数据表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysDictDataServiceImpl  implements SysDictDataService{

    private final SysDictDataMapper sysDictDataMapper;

    @Override
    public BaseMapper<SysDictData> getMapper() {
        return sysDictDataMapper;
    }

    @Override
    public Class<SysDictData> getEntityClass() {
        return SysDictData.class;
    }

}
