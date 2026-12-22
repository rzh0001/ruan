package com.ruanzh.sys.dao;

import org.apache.ibatis.annotations.Mapper;
import com.mybatisflex.core.BaseMapper;
import com.ruanzh.sys.entity.SysAccount;

/**
 * 用户表 映射层。
 *
 * <p>原生 SQL 已全部清理（无业务调用的 @Select/@Update）；需要查询请使用
 * {@code BaseMapper} 继承方法或 QueryWrapper。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface AccountMapper extends BaseMapper<SysAccount> {
}
