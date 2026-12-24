package com.ruanzh.pm.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.pm.dao.PmTaskStateMapper;
import com.ruanzh.pm.entity.PmTaskState;
import com.ruanzh.pm.service.PmTaskStateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * PmTaskState 服务层实现（基础 CRUD，业务逻辑放 BizService）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class PmTaskStateServiceImpl extends BaseServiceImpl<PmTaskStateMapper, PmTaskState> implements PmTaskStateService {

}
