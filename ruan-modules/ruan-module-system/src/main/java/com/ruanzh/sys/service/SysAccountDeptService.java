package com.ruanzh.sys.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysAccountDept;

import java.util.List;
import java.util.UUID;

/**
 * 账户-部门关联表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysAccountDeptService extends BaseService<SysAccountDept> {

    /**
     * 查询账户所有启用的部门关联
     *
     * @param accountId 账户ID
     * @return 关联列表
     */
    List<SysAccountDept> listEnabledByAccount(UUID accountId);

    /**
     * 查询账户在某部门的启用关联
     *
     * @param accountId 账户ID
     * @param deptId    部门ID
     * @return 关联（可空）
     */
    SysAccountDept getByAccountAndDept(UUID accountId, UUID deptId);
}
