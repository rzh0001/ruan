package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.dao.SysDeptMapper;
import com.ruanzh.sys.service.SysDeptService;
import org.springframework.stereotype.Service;

/**
 * 部门表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysDeptServiceImpl extends ServiceImpl<SysDeptMapper, SysDept>  implements SysDeptService{

}
