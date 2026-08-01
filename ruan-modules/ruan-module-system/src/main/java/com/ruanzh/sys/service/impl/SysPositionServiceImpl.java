package com.ruanzh.sys.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.dao.SysPositionMapper;
import com.ruanzh.sys.service.SysPositionService;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

/**
 * 职位表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysPositionServiceImpl extends BaseServiceImpl<SysPositionMapper, SysPosition> implements SysPositionService {

}
