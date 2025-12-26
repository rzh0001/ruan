package com.ruanzh.sys.utils;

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
        return buildDictTree(dictDataList, 0L);
    }

    /**
     * 构建字典数据树形结构
     *
     * @param dictDataList 字典数据列表
     * @param parentId 父级ID
     * @return 树形结构列表
     */
    public List<SysDictDataTreeVO> buildDictTree(List<SysDictData> dictDataList, Long parentId) {
        List<SysDictDataTreeVO> treeList = new ArrayList<>();
        
        for (SysDictData dictData : dictDataList) {
            if (Objects.equals(dictData.getParentId(), parentId)) {
                List<SysDictDataTreeVO> children = buildDictTree(dictDataList, dictData.getId());
                
                SysDictDataTreeVO treeNode = new SysDictDataTreeVO(
                        dictData.getId(),
                        dictData.getDictType(),
                        dictData.getDictLabel(),
                        dictData.getDictValue(),
                        dictData.getParentId(),
                        dictData.getLevelPath(),
                        dictData.getSortOrder(),
                        dictData.getCssClass(),
                        dictData.getListClass(),
                        dictData.getIsDefault(),
                        dictData.getStatus(),
                        dictData.getRemark(),
                        children
                );
                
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
        return new SysDictDataTreeVO(
                dictData.getId(),
                dictData.getDictType(),
                dictData.getDictLabel(),
                dictData.getDictValue(),
                dictData.getParentId(),
                dictData.getLevelPath(),
                dictData.getSortOrder(),
                dictData.getCssClass(),
                dictData.getListClass(),
                dictData.getIsDefault(),
                dictData.getStatus(),
                dictData.getRemark(),
                new ArrayList<>()
        );
    }

    /**
     * 获取字典数据的所有父级ID
     *
     * @param dictDataList 字典数据列表
     * @param targetId 目标ID
     * @return 父级ID列表（从根到父级）
     */
    public List<Long> getParentIds(List<SysDictData> dictDataList, Long targetId) {
        List<Long> parentIds = new ArrayList<>();
        SysDictData target = dictDataList.stream()
                .filter(item -> Objects.equals(item.getId(), targetId))
                .findFirst()
                .orElse(null);
        
        if (target != null && target.getParentId() != null && target.getParentId() > 0) {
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
    public List<Long> getChildrenIds(List<SysDictData> dictDataList, Long parentId) {
        List<Long> childrenIds = new ArrayList<>();
        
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
    public boolean isCircularReference(List<SysDictData> dictDataList, Long id, Long parentId) {
        if (parentId == null || parentId == 0) {
            return false;
        }
        
        if (Objects.equals(id, parentId)) {
            return true;
        }
        
        List<Long> childrenIds = getChildrenIds(dictDataList, id);
        return childrenIds.contains(parentId);
    }

    /**
     * 构建层级路径
     *
     * @param dictDataList 字典数据列表
     * @param targetId 目标ID
     * @return 层级路径，如：1/2/3
     */
    public String buildLevelPath(List<SysDictData> dictDataList, Long targetId) {
        List<Long> parentIds = getParentIds(dictDataList, targetId);
        if (parentIds.isEmpty()) {
            return String.valueOf(targetId);
        } else {
            parentIds.add(targetId);
            return parentIds.stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining("/"));
        }
    }
}