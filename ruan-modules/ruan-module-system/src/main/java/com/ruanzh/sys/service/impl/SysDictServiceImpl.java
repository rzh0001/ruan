package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysDict;
import com.ruanzh.sys.dao.SysDictMapper;
import com.ruanzh.sys.service.SysDictService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.mybatisflex.core.BaseMapper;

/**
 * 字典表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysDictServiceImpl  implements SysDictService{

    private final SysDictMapper sysDictMapper;

    @Override
    public BaseMapper<SysDict> getMapper() {
        return sysDictMapper;
    }

    @Override
    public Class<SysDict> getEntityClass() {
        return SysDict.class;
    }

}
