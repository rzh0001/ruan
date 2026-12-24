package com.ruanzh.pm.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.pm.dao.PmPlanMapper;
import com.ruanzh.pm.entity.PmPlan;
import com.ruanzh.pm.service.PmPlanService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * PmPlan 服务层实现（基础 CRUD，业务逻辑放 BizService）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class PmPlanServiceImpl extends BaseServiceImpl<PmPlanMapper, PmPlan> implements PmPlanService {

}
