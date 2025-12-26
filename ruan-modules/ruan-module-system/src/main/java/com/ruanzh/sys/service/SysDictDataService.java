package com.ruanzh.sys.service;

import com.ruanzh.service.BaseService;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import java.util.List;

/**
 * 字典数据表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysDictDataService extends BaseService<SysDictData> {

    /**
     * 获取树形结构数据
     *
     * @return 树形结构列表
     */
    List<SysDictDataTreeVO> getTree();

    /**
     * 根据字典类型获取树形结构数据
     *
     * @param dictType 字典类型标识
     * @return 树形结构列表
     */
    List<SysDictDataTreeVO> getTreeByDictType(String dictType);

    /**
     * 根据字典类型获取字典数据列表
     *
     * @param dictType 字典类型标识
     * @return 字典数据列表
     */
    List<SysDictData> getListByDictType(String dictType);

}
