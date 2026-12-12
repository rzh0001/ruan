package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysOperationLogMapper;
import com.ruanzh.sys.entity.SysOperationLog;
import com.ruanzh.sys.entity.dto.SysOperationLogQueryDto;
import com.ruanzh.sys.service.SysOperationLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import static com.ruanzh.sys.entity.table.SysOperationLogTableDef.SYS_OPERATION_LOG;

/**
 * 操作审计日志服务实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysOperationLogServiceImpl extends BaseServiceImpl<SysOperationLogMapper, SysOperationLog>
        implements SysOperationLogService {

    /** 单页最大条数，与查询 DTO 的校验保持一致。 */
    private static final int MAX_PAGE_SIZE = 200;

    @Override
    public Page<SysOperationLog> pageQuery(SysOperationLogQueryDto dto) {
        SysOperationLogQueryDto query = dto != null ? dto : new SysOperationLogQueryDto(null, null, null, null, null, null, null);
        QueryWrapper queryWrapper = QueryWrapper.create();

        if (hasText(query.module())) {
            queryWrapper.and(SYS_OPERATION_LOG.MODULE.eq(query.module()));
        }
        if (hasText(query.operatorName())) {
            queryWrapper.and(SYS_OPERATION_LOG.OPERATOR_NAME.like("%" + query.operatorName() + "%"));
        }
        if (query.status() != null) {
            queryWrapper.and(SYS_OPERATION_LOG.STATUS.eq(query.status()));
        }
        if (query.startTime() != null) {
            queryWrapper.and(SYS_OPERATION_LOG.OPERATION_TIME.ge(query.startTime()));
        }
        if (query.endTime() != null) {
            queryWrapper.and(SYS_OPERATION_LOG.OPERATION_TIME.le(query.endTime()));
        }
        queryWrapper.orderBy(SYS_OPERATION_LOG.OPERATION_TIME.desc());

        int pageNum = query.pageNum() != null && query.pageNum() > 0 ? query.pageNum() : 1;
        int pageSize = query.pageSize() != null && query.pageSize() > 0
                ? Math.min(query.pageSize(), MAX_PAGE_SIZE) : 20;
        return page(new Page<>(pageNum, pageSize), queryWrapper);
    }

    /**
     * 异步落库。这里必须 catch 全部异常并打印完整堆栈：
     * 审计日志是旁路逻辑，任何失败都不能影响业务方法，也不能被 @Async 吞成无声失败。
     */
    @Async
    @Override
    public void saveAsync(SysOperationLog operationLog) {
        try {
            if (operationLog != null) {
                save(operationLog);
            }
        } catch (Throwable t) {
            log.error("异步保存操作审计日志失败: module={}, action={}, operator={}, params={}",
                    operationLog == null ? null : operationLog.getModule(),
                    operationLog == null ? null : operationLog.getAction(),
                    operationLog == null ? null : operationLog.getOperatorName(),
                    operationLog == null ? null : operationLog.getParams(),
                    t);
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
