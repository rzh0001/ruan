package com.ruanzh.sys.utils;
import java.util.UUID;

import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import lombok.experimental.UtilityClass;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 字典数据工具类
 * 提供字典数据处理的通用方法
 *
 * @author ruanzh
 * @since 1.0
 */
@UtilityClass
public class DictUtils {

    /**
     * 构建字典数据树形结构
     *
     * @param dictDataList 字典数据列表
     * @return 树形结构列表
     */
    public List<SysDictDataTreeVO> buildDictTree(List<SysDictData> dictDataList) {
        return buildDictTree(dictDataList, null);
    }

    /**
     * 构建字典数据树形结构
     *
     * @param dictDataList 字典数据列表
     * @param parentId 父级ID
     * @return 树形结构列表
     */
    public List<SysDictDataTreeVO> buildDictTree(List<SysDictData> dictDataList, UUID parentId) {
        List<SysDictDataTreeVO> treeList = new ArrayList<>();
        
        for (SysDictData dictData : dictDataList) {
            if (Objects.equals(dictData.getParentId(), parentId)) {
                List<SysDictDataTreeVO> children = buildDictTree(dictDataList, dictData.getId());
                
                SysDictDataTreeVO treeNode = toTreeVOSafe(dictData);
                treeNode.setChildren(children);
                
                treeList.add(treeNode);
            }
        }
        
        return treeList;
    }

    /**
     * 将字典数据转换为树形VO
     *
     * @param dictData 字典数据
     * @return 树形VO
     */
    public SysDictDataTreeVO toTreeVO(SysDictData dictData) {
        return new SysDictDataTreeVO()
                .setId(dictData.getId())
                .setDictCode(dictData.getDictCode())
                .setDictLabel(dictData.getDictLabel())
                .setDictValue(dictData.getDictValue())
                .setParentId(dictData.getParentId())
                .setSortOrder(dictData.getSortOrder())
                .setTagColor(dictData.getTagColor())
                .setRemark(dictData.getRemark())
                .setChildren(new ArrayList<>());
    }

    /**
     * 将字典数据转换为树形VO（使用BeanUtils，更安全）
     *
     * @param dictData 字典数据
     * @return 树形VO
     */
    public SysDictDataTreeVO toTreeVOSafe(SysDictData dictData) {
        if (dictData == null) {
            return null;
        }
        
        SysDictDataTreeVO treeVO = new SysDictDataTreeVO();
        treeVO.setId(dictData.getId());
        treeVO.setDictCode(dictData.getDictCode());
        treeVO.setDictLabel(dictData.getDictLabel());
        treeVO.setDictValue(dictData.getDictValue());
        treeVO.setParentId(dictData.getParentId());
        treeVO.setSortOrder(dictData.getSortOrder());
        treeVO.setTagColor(dictData.getTagColor());
        treeVO.setRemark(dictData.getRemark());
        treeVO.setChildren(new ArrayList<>());
        return treeVO;
    }

    /**
     * 获取字典数据的所有父级ID
     *
     * @param dictDataList 字典数据列表
     * @param targetId 目标ID
     * @return 父级ID列表（从根到父级）
     */
    public List<UUID> getParentIds(List<SysDictData> dictDataList, UUID targetId) {
        List<UUID> parentIds = new ArrayList<>();
        SysDictData target = dictDataList.stream()
                .filter(item -> Objects.equals(item.getId(), targetId))
                .findFirst()
                .orElse(null);
        
        if (target != null && target.getParentId() != null) {
            parentIds.addAll(getParentIds(dictDataList, target.getParentId()));
            parentIds.add(target.getParentId());
        }
        
        return parentIds;
    }

    /**
     * 获取字典数据的所有子级ID
     *
     * @param dictDataList 字典数据列表
     * @param parentId 父级ID
     * @return 子级ID列表
     */
    public List<UUID> getChildrenIds(List<SysDictData> dictDataList, UUID parentId) {
        List<UUID> childrenIds = new ArrayList<>();
        
        List<SysDictData> children = dictDataList.stream()
                .filter(item -> Objects.equals(item.getParentId(), parentId))
                .collect(Collectors.toList());
        
        for (SysDictData child : children) {
            childrenIds.add(child.getId());
            childrenIds.addAll(getChildrenIds(dictDataList, child.getId()));
        }
        
        return childrenIds;
    }

    /**
     * 检查是否为循环引用
     *
     * @param dictDataList 字典数据列表
     * @param id 当前ID
     * @param parentId 父级ID
     * @return 是否为循环引用
     */
    public boolean isCircularReference(List<SysDictData> dictDataList, UUID id, UUID parentId) {
        if (parentId == null) {
            return false;
        }
        
        if (Objects.equals(id, parentId)) {
            return true;
        }
        
        List<UUID> childrenIds = getChildrenIds(dictDataList, id);
        return childrenIds.contains(parentId);
    }

}