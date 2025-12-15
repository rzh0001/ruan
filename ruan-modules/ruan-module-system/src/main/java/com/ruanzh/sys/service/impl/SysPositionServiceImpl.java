package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.dao.SysPositionMapper;
import com.ruanzh.sys.service.SysPositionService;
import org.springframework.stereotype.Service;

/**
 * 职位表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysPositionServiceImpl extends ServiceImpl<SysPositionMapper, SysPosition>  implements SysPositionService{

}
