package com.ruanzh.pm.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.pm.dao.PmTaskActivityMapper;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.service.PmTaskActivityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * PmTaskActivity 服务层实现（基础 CRUD，业务逻辑放 BizService）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class PmTaskActivityServiceImpl extends BaseServiceImpl<PmTaskActivityMapper, PmTaskActivity> implements PmTaskActivityService {

}
