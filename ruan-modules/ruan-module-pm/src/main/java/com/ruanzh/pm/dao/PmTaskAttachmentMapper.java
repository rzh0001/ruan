package com.ruanzh.pm.dao;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.pm.entity.PmTaskAttachment;
import org.apache.ibatis.annotations.Mapper;

/**
 * PmTaskAttachment 映射层（表 {@code PmTaskAttachment} 对应的 pm_ 表）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Mapper
public interface PmTaskAttachmentMapper extends BaseMapper<PmTaskAttachment> {

}
