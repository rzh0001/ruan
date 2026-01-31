package com.ruanzh.sys.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import com.ruanzh.sys.entity.vo.SysDictDataSimpleVO;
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
     * @param dictCode 字典标识
     * @return 树形结构列表
     */
    List<SysDictDataTreeVO> getTreeByDictCode(String dictCode);

    /**
     * 根据字典类型获取字典数据列表
     *
     * @param dictCode 字典标识
     * @return 字典数据列表
     */
    List<SysDictData> getListByDictCode(String dictCode);

    /**
     * 获取所有字典数据（按字典编码归类）
     *
     * @return 按字典编码归类的字典数据
     */
    java.util.Map<String, List<SysDictData>> getAllGroupedByDictCode();

    /**
     * 获取所有字典数据（按字典编码归类，精简版）
     *
     * @return 按字典编码归类的字典数据（精简版）
     */
    java.util.Map<String, List<SysDictDataSimpleVO>> getAllGroupedSimple();

}