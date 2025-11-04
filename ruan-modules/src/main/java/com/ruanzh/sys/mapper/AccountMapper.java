package com.ruanzh.sys.mapper;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.Account;

/**
 * 用户表 映射层。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface AccountMapper extends BaseMapper<Account> {

}
