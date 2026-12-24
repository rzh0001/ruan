package com.ruanzh.pm.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.pm.dao.PmBadCaseMapper;
import com.ruanzh.pm.entity.PmBadCase;
import com.ruanzh.pm.service.PmBadCaseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * PmBadCase 服务层实现（基础 CRUD，业务逻辑放 BizService）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class PmBadCaseServiceImpl extends BaseServiceImpl<PmBadCaseMapper, PmBadCase> implements PmBadCaseService {

}
