package com.ruanzh.pm.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.pm.dao.PmTaskStandardMapper;
import com.ruanzh.pm.entity.PmTaskStandard;
import com.ruanzh.pm.service.PmTaskStandardService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * PmTaskStandard 服务层实现（基础 CRUD，业务逻辑放 BizService）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class PmTaskStandardServiceImpl extends BaseServiceImpl<PmTaskStandardMapper, PmTaskStandard> implements PmTaskStandardService {

}
