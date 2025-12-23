package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.dao.SysDeptMapper;
import com.ruanzh.sys.service.SysDeptService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.mybatisflex.core.BaseMapper;

/**
 * 部门表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysDeptServiceImpl  implements SysDeptService{

    private final SysDeptMapper sysDeptMapper;

    @Override
    public BaseMapper<SysDept> getMapper() {
        return sysDeptMapper;
    }

    @Override
    public Class<SysDept> getEntityClass() {
        return SysDept.class;
    }

}
