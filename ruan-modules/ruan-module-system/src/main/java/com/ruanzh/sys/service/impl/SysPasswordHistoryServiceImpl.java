package com.ruanzh.sys.service.impl;
import java.util.UUID;

import com.mybatisflex.core.logicdelete.LogicDeleteManager;
import com.mybatisflex.core.query.QueryChain;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysPasswordHistoryMapper;
import com.ruanzh.sys.entity.SysPasswordHistory;
import com.ruanzh.sys.service.SysPasswordHistoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

import static com.ruanzh.sys.entity.table.SysPasswordHistoryTableDef.SYS_PASSWORD_HISTORY;

/**
 * 账户密码历史 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysPasswordHistoryServiceImpl
        extends BaseServiceImpl<SysPasswordHistoryMapper, SysPasswordHistory>
        implements SysPasswordHistoryService {

    /**
     * 查询某账户最近 N 条历史密码（按写入时间倒序）。
     */
    @Override
    public List<SysPasswordHistory> listRecentByAccountId(UUID accountId,
                                                          Integer limit) {
        // 同账户按 id 倒序即写入倒序（id 自增），避免 created 时间戳相同导致排序不稳定
        QueryChain<SysPasswordHistory> chain = queryChain()
                .where(SYS_PASSWORD_HISTORY.ACCOUNT_ID.eq(accountId))
                .orderBy(SYS_PASSWORD_HISTORY.ID.desc());
        return limit == null || limit <= 0 ? chain.list() : chain.limit(limit).list();
    }

    /**
     * 清理某账户超出保留数量的最旧记录（只保留最近 keep 条）。
     */
    @Override
    public void pruneHistory(UUID accountId,
                             Integer keep) {
        if (keep == null || keep <= 0) {
            return;
        }
        // 按 id 倒序取前 keep 条之外的所有 id，即为要删除的最旧记录（跳过最近 keep 条）
        List<UUID> staleIds = queryChain()
                .select(SYS_PASSWORD_HISTORY.ID)
                .where(SYS_PASSWORD_HISTORY.ACCOUNT_ID.eq(accountId))
                .orderBy(SYS_PASSWORD_HISTORY.ID.desc())
                .offset(keep)
                .limit(1000)
                .list()
                .stream()
                .map(SysPasswordHistory::getId)
                .collect(Collectors.toList());
        if (staleIds.isEmpty()) {
            return;
        }
        // 密码历史裁剪必须物理删除（日志只增不改不删的保留策略是物理清理旧记录，不能留下 deleted=1 的软删垃圾行）
        LogicDeleteManager.execWithoutLogicDelete(() -> removeByIds(staleIds));
        log.debug("清理账户 {} 超过保留数量 {} 条的旧密码历史，清理 {} 条", accountId, keep, staleIds.size());
    }

}