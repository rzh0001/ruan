package com.ruanzh.sys.service;
import java.util.UUID;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysPasswordHistory;

import java.util.List;

/**
 * 账户密码历史 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysPasswordHistoryService extends BaseService<SysPasswordHistory> {

    /**
     * 查询某账户最近 N 条历史密码（按时间倒序）。
     *
     * @param accountId 账户ID
     * @param limit     最多返回条数
     * @return 历史密码列表
     */
    List<SysPasswordHistory> listRecentByAccountId(UUID accountId, Integer limit);

    /**
     * 删除某账户超出保留数量的最旧历史（只保留最近 keep 条）。
     */
    void pruneHistory(UUID accountId, Integer keep);

}