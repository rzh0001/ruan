package com.ruanzh.sys.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * 字典树形结构视图对象
 * 专门用于前端树形组件展示
 *
 * @author ruanzh
 * @since 1.0
 */
public record SysDictTreeVO(
    /** 节点ID */
    @Schema(description = "节点ID")
    Long id,
    
    /** 节点标签 */
    @Schema(description = "节点标签")
    String label,
    
    /** 节点值 */
    @Schema(description = "节点值")
    String value,
    
    /** 父节点ID */
    @Schema(description = "父节点ID")
    Long parentId,
    
    /** 是否为叶子节点 */
    @Schema(description = "是否为叶子节点")
    Boolean isLeaf,
    
    /** 节点状态 */
    @Schema(description = "节点状态：0-禁用 1-启用")
    Integer status,
    
    /** 排序 */
    @Schema(description = "排序")
    Integer sortOrder,
    
    /** CSS类名 */
    @Schema(description = "CSS类名")
    String cssClass,
    
    /** 子节点列表 */
    @Schema(description = "子节点列表")
    List<SysDictTreeVO> children
) {}