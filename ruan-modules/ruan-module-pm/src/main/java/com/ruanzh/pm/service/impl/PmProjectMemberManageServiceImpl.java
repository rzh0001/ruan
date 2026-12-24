package com.ruanzh.pm.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.pm.dao.PmProjectMemberManageMapper;
import com.ruanzh.pm.entity.PmProjectMemberManage;
import com.ruanzh.pm.service.PmProjectMemberManageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * PmProjectMemberManage 服务层实现（基础 CRUD，业务逻辑放 BizService）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class PmProjectMemberManageServiceImpl extends BaseServiceImpl<PmProjectMemberManageMapper, PmProjectMemberManage> implements PmProjectMemberManageService {

}
