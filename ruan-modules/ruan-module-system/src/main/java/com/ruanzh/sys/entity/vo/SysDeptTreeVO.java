package com.ruanzh.sys.entity.vo;

import com.ruanzh.sys.entity.SysDept;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 部门树形结构VO
 * 用于构建部门树形数据结构
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SysDeptTreeVO extends SysDept {
    
    /**
     * 子部门列表
     */
    private List<SysDeptTreeVO> children;
}