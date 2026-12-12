package com.ruanzh.sys.service;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysOperationLog;
import com.ruanzh.sys.entity.dto.SysOperationLogQueryDto;

/**
 * 操作审计日志服务。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysOperationLogService extends BaseService<SysOperationLog> {

    /**
     * 按条件分页查询日志（模块、操作人、状态、时间范围）。
     */
    Page<SysOperationLog> pageQuery(SysOperationLogQueryDto queryDto);

    /**
     * 异步保存一条审计日志。实现内部必须兜住全部异常，绝不允许影响业务线程或业务结果。
     */
    void saveAsync(SysOperationLog operationLog);
}
