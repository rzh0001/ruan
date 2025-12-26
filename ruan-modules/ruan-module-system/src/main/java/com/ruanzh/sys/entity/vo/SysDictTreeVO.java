package com.ruanzh.sys.entity.vo;

import com.ruanzh.sys.entity.SysDict;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.ArrayList;

/**
 * 字典表树形视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "字典表树形视图对象")
public record SysDictTreeVO(
    @Schema(description = "字典ID")
    Long id,

    @Schema(description = "字典名称")
    String dictName,

    @Schema(description = "字典标识")
    String dictCode,

    @Schema(description = "字典描述")
    String description,

    @Schema(description = "子节点列表")
    List<SysDictTreeVO> children
) {
    
    /**
     * 创建树形节点（不含子节点）
     */
    public static SysDictTreeVO of(SysDict entity) {
        if (entity == null) {
            return null;
        }
        
        return new SysDictTreeVO(
            entity.getId(),

            entity.getDictName(),

            entity.getDictCode(),

            entity.getDescription(),

            new ArrayList<>()
        );
    }
    
    /**
     * 添加子节点
     */
    public SysDictTreeVO addChild(SysDictTreeVO child) {
        if (child != null) {
            this.children.add(child);
        }
        return this;
    }
    
    /**
     * 添加多个子节点
     */
    public SysDictTreeVO addChildren(List<SysDictTreeVO> children) {
        if (children != null && !children.isEmpty()) {
            this.children.addAll(children);
        }
        return this;
    }
}