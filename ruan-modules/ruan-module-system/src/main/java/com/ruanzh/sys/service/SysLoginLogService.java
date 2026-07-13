package com.ruanzh.sys.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysLoginLog;

import java.util.List;

/**
 * 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysLoginLogService extends BaseService<SysLoginLog> {


    List<SysLoginLog> listByAccountId(Long accountId,
                                      Integer limit);
}
