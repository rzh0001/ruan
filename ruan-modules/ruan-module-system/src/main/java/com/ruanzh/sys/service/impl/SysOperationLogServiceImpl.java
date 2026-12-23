package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysOperationLogMapper;
import com.ruanzh.sys.entity.SysOperationLog;
import com.ruanzh.sys.entity.dto.SysOperationLogQueryDto;
import com.ruanzh.sys.service.SysOperationLogService;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;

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
        SysOperationLogQueryDto query = dto != null ? dto
                : new SysOperationLogQueryDto(null, null, null, null, null, null, null, null, null, null);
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
        if (hasText(query.authType())) {
            queryWrapper.and(SYS_OPERATION_LOG.AUTH_TYPE.eq(query.authType().trim()));
        }
        if (hasText(query.apiKey())) {
            queryWrapper.and(SYS_OPERATION_LOG.API_KEY.eq(query.apiKey().trim()));
        }
        if (hasText(query.traceId())) {
            queryWrapper.and(SYS_OPERATION_LOG.TRACE_ID.eq(query.traceId().trim()));
        }
        queryWrapper.orderBy(SYS_OPERATION_LOG.OPERATION_TIME.desc());

        int pageNum = query.pageNum() != null && query.pageNum() > 0 ? query.pageNum() : 1;
        int pageSize = query.pageSize() != null && query.pageSize() > 0
                ? Math.min(query.pageSize(), MAX_PAGE_SIZE) : 20;
        return page(new Page<>(pageNum, pageSize), queryWrapper);
    }

    /**
     * 审计日志防篡改：禁止删除当前登录人自己产生的操作记录。
     *
     * <p>在三步式删除的“删除前检查”阶段按 operatorId 与当前登录 UUID 比对。
     * 未登录（取不到 loginId）时不拦截；若未来恢复删除接口，需在 Controller 侧以
     * {@code @SaCheckRole("admin")} 或等价权限码兜底鉴权（当前删除端点已移除）。</p>
     *
     * <p><b>保留原因</b>：删除端点已从 Controller 移除（当前无 HTTP 删除入口，生产路径不会触发本钩子）；
     * {@link com.ruanzh.orm.DeleteTimeLogicDeleteProcessor} 在逻辑删除 SQL 生成阶段
     * （buildLogicDeletedSet）对 {@code sys_operation_log} 等日志表抛 {@code BusinessException} 兜底。
     * 保留本钩子作为未来恢复日志删除能力时的防篡改兜底（服务层若直接调用 deleteEntity/batchDeleteEntity，
     * 钩子仍会先执行并拒绝删除当前登录人自己的日志）。</p>
     */
    @Override
    public SysOperationLog deleteCheck(Serializable id) {
        SysOperationLog entity = super.deleteCheck(id);
        UUID currentLoginId = SaTokenUtils.getLoginIdAsUuid();
        if (currentLoginId != null && currentLoginId.equals(entity.getOperatorId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "禁止删除当前登录人自己的操作日志");
        }
        return entity;
    }

    /**
     * 批量删除防篡改：选中记录中只要包含当前登录人自己的日志就整体拒绝（fail-closed）。
     *
     * <p>选择“抛错”而非“过滤”：基类 {@code batchDeleteEntity} 使用原始 id 列表执行删除，
     * 仅在检查钩子里过滤无法真正排除这些 id；抛错与单条删除行为一致，也避免静默的部分成功。</p>
     *
     * <p><b>保留原因</b>：删除端点已从 Controller 移除（当前无 HTTP 删除入口，生产路径不会触发本钩子）；
     * {@link com.ruanzh.orm.DeleteTimeLogicDeleteProcessor} 在逻辑删除 SQL 生成阶段
     * （buildLogicDeletedSet）对 {@code sys_operation_log} 等日志表抛 {@code BusinessException} 兜底。
     * 保留本钩子作为未来恢复日志删除能力时的防篡改兜底（服务层若直接调用 deleteEntity/batchDeleteEntity，
     * 钩子仍会先执行；批量路径下选中记录只要包含当前登录人自己的日志就整体拒绝（fail-closed））。</p>
     */
    @Override
    public List<SysOperationLog> batchDeleteCheck(List<? extends Serializable> ids) {
        List<SysOperationLog> entities = super.batchDeleteCheck(ids);
        UUID currentLoginId = SaTokenUtils.getLoginIdAsUuid();
        if (currentLoginId != null) {
            boolean containsOwnLog = entities.stream()
                    .anyMatch(entity -> currentLoginId.equals(entity.getOperatorId()));
            if (containsOwnLog) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "批量删除包含当前登录人自己的操作日志，禁止删除");
            }
        }
        return entities;
    }

    /**
     * 异步落库。这里必须 catch 全部异常并打印完整堆栈：
     * 审计日志是旁路逻辑，任何失败都不能影响业务方法，也不能被 @Async 吞成无声失败。
     *
     * <p>异步线程无请求级快照/认证上下文：写库显式套 {@code SystemContext.callAsInternal}，
     * 避免数据权限方言在异步线程按「未登录」注入 1=0 导致审计落库失败（审计是系统内部写入）。</p>
     */
    @Async
    @Override
    public void saveAsync(SysOperationLog operationLog) {
        try {
            if (operationLog != null) {
                com.ruanzh.context.SystemContext.runAsInternal(() -> save(operationLog));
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
