package com.ruanzh.sys.service.impl;
import java.util.UUID;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.service.SysRoleService;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import java.util.List;

/**
 * 角色表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysRoleServiceImpl extends BaseServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {

    @Override
    public List<SysRole> getRolesByUserId(UUID userId) {
        return getMapper().selectRolesByAccountId(userId);
    }
    
    @Override
    public Integer getUserDataScope(UUID userId) {
        Integer dataScope = getMapper().selectAccountMaxDataScope(userId);
        // 无角色/无有效配置时默认「仅本人」：数字 4 是最窄档位，
        // 不能返回 3(本部门)，否则未分配角色的账户能看见整个部门的数据。
        return dataScope != null ? dataScope : DataScopeConstants.SELF_ONLY;
    }

}