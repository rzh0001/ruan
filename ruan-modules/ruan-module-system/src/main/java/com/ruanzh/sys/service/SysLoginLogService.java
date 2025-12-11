package com.ruanzh.sys.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.sys.entity.SysLoginLog;

import java.util.List;

/**
 * 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysLoginLogService extends IService<SysLoginLog> {


    List<SysLoginLog> listByAccountId(Long accountId,
                                      Integer limit);
}
