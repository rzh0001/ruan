package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysAccountDeptMapper;
import com.ruanzh.sys.entity.SysAccountDept;
import com.ruanzh.sys.service.SysAccountDeptService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * 账户-部门关联表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysAccountDeptServiceImpl
        extends BaseServiceImpl<SysAccountDeptMapper, SysAccountDept>
        implements SysAccountDeptService {

    @Override
    public List<SysAccountDept> listEnabledByAccount(UUID accountId) {
        if (accountId == null) {
            return List.of();
        }
        QueryWrapper query = QueryWrapper.create()
                .where("account_id = ?", accountId)
                .and("status = ?", 1);
        return getMapper().selectListByQuery(query);
    }

    @Override
    public SysAccountDept getByAccountAndDept(UUID accountId, UUID deptId) {
        if (accountId == null || deptId == null) {
            return null;
        }
        QueryWrapper query = QueryWrapper.create()
                .where("account_id = ?", accountId)
                .and("dept_id = ?", deptId)
                .and("status = ?", 1)
                .limit(1);
        return getMapper().selectOneByQuery(query);
    }
}
