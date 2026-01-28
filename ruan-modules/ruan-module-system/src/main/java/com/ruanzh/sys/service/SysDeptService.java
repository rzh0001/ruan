package com.ruanzh.sys.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
import java.util.List;

/**
 * 部门表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysDeptService extends BaseService<SysDept> {

    /**
     * 获取树形结构数据
     *
     * @return 树形结构列表
     */
    List<SysDeptTreeVO> getTree();

}