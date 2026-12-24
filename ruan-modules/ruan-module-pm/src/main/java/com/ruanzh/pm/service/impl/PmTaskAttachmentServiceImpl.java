package com.ruanzh.pm.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.pm.dao.PmTaskAttachmentMapper;
import com.ruanzh.pm.entity.PmTaskAttachment;
import com.ruanzh.pm.service.PmTaskAttachmentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * PmTaskAttachment 服务层实现（基础 CRUD，业务逻辑放 BizService）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class PmTaskAttachmentServiceImpl extends BaseServiceImpl<PmTaskAttachmentMapper, PmTaskAttachment> implements PmTaskAttachmentService {

}
