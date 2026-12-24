package com.ruanzh.pm.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.pm.dao.PmTaskCaseMapper;
import com.ruanzh.pm.entity.PmTaskCase;
import com.ruanzh.pm.service.PmTaskCaseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * PmTaskCase 服务层实现（基础 CRUD，业务逻辑放 BizService）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class PmTaskCaseServiceImpl extends BaseServiceImpl<PmTaskCaseMapper, PmTaskCase> implements PmTaskCaseService {

}
