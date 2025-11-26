package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.LoginLog;

import java.util.List;

/**
 * 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface LoginLogService extends IService<LoginLog> {


    List<LoginLog> listByAccountId(Long accountId,
                                   Integer limit);
}
