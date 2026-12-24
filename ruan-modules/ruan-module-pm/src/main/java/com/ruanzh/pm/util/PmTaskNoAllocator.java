package com.ruanzh.pm.util;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;

/**
 * 任务编号分配器：{@code pm_project.num_seq} 事务计数器（PRD §8.3.3(5) / PM技术设计.md §5.3）。
 *
 * <p>创建任务同事务内原子自增计数器并取新值：
 * {@code UPDATE pm_project SET num_seq = num_seq + 1 WHERE id = ? AND deleted = 0}，
 * 再在当前读中取 {@code num_seq}；<b>不递增 version</b>（避免高频建任务无谓触发并发改项目的 409）；唯一键
 * {@code uk_pm_task_project_num_dt(project_id, num, delete_time)} 仅作兜底、无应用层重试。防重复提交走
 * ruan-commons 通用 {@code @Idempotent}（不自建幂等组件）。</p>
 *
 * <p>项目不存在/已逻辑删/当前登录账户无权访问该项目（方言过滤）→ 影响 0 行 → 抛
 * {@link BusinessException}（404 语义：项目不可见）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PmTaskNoAllocator {

    private final PmProjectMapper pmProjectMapper;

    /**
     * 为指定项目分配下一个任务序号（须在创建任务的事务内调用）。
     *
     * @param projectId 项目 ID
     * @return 新分配的项目内序号 {@code num}（≥ 1）
     * @throws BusinessException 项目不存在/已删/不可见（400 参数非法或 404 项目不存在）
     */
    public int allocate(UUID projectId) {
        if (projectId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "项目ID不能为空");
        }
        // 只自增 num_seq（PRD §8.3.3(5) / PM技术设计.md §5.3）：不递增 pm_project.version，避免高频建任务
        // 无谓地让并发改项目设置/转让 owner 的乐观锁更新命中 0 行被误判 409；唯一键 uk_pm_task_project_num_dt 兜底。
        boolean updated = UpdateChain.of(pmProjectMapper)
                .setRaw(PM_PROJECT.NUM_SEQ, PM_PROJECT.NUM_SEQ.add(1))
                .where(PM_PROJECT.ID.eq(projectId))
                .update();
        if (!updated) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见");
        }
        PmProject project = pmProjectMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT.ID.eq(projectId)));
        if (project == null || project.getNumSeq() == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见");
        }
        int num = project.getNumSeq();
        log.debug("[PM] 分配任务编号: projectId={}, num={}", projectId, num);
        return num;
    }

    /**
     * 任务对外 key：{@code project.key + "-" + num}（如 PROJ-123）。
     *
     * @param projectKey 项目 KEY
     * @param num        任务序号
     * @return 任务 key
     */
    public static String taskKey(String projectKey, int num) {
        return Objects.requireNonNull(projectKey, "projectKey") + "-" + num;
    }
}
