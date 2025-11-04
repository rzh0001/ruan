package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.mapper.AccountMapper;
import com.ruanzh.sys.service.AccountService;
import org.springframework.stereotype.Service;

/**
 * 用户表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class AccountServiceImpl extends ServiceImpl<AccountMapper, Account>  implements AccountService{

}
