package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.sys.service.SysAccountService;
import org.springframework.stereotype.Service;

/**
 * 用户表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysAccountServiceImpl extends ServiceImpl<SysAccountMapper, SysAccount>  implements SysAccountService{

}
