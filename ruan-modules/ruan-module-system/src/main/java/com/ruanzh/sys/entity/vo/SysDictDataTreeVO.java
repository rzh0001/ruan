package com.ruanzh.sys.entity.vo;

import com.ruanzh.sys.entity.SysDictData;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDateTime;

/**
 * 字典数据表树形视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "字典数据表树形视图对象")
public record SysDictDataTreeVO(
    @Schema(description = "字典数据ID")
    Long id,

    @Schema(description = "字典标识")
    String dictCode,

    @Schema(description = "字典标签（显示值）")
    String dictLabel,

    @Schema(description = "字典键值（实际值）")
    String dictValue,

    @Schema(description = "父级字典ID")
    Long parentId,

    @Schema(description = "层级路径")
    String levelPath,

    @Schema(description = "显示顺序")
    Integer sortOrder,

    @Schema(description = "CSS类名")
    String cssClass,

    @Schema(description = "列表样式类名")
    String listClass,

    @Schema(description = "是否默认")
    Integer isDefault,

    @Schema(description = "状态")
    Integer status,

    @Schema(description = "备注")
    String remark,

    @Schema(description = "子节点列表")
    List<SysDictDataTreeVO> children
) {
    
    /**
     * 创建树形节点（不含子节点）
     */
    public static SysDictDataTreeVO of(SysDictData entity) {
        if (entity == null) {
            return null;
        }
        
        return new SysDictDataTreeVO(
            entity.getId(),

            entity.getDictCode(),

            entity.getDictLabel(),

            entity.getDictValue(),

            entity.getParentId(),

            entity.getLevelPath(),

            entity.getSortOrder(),

            entity.getCssClass(),

            entity.getListClass(),

            entity.getIsDefault(),

            entity.getStatus(),

            entity.getRemark(),

            new ArrayList<>()
        );
    }
    
    /**
     * 添加子节点
     */
    public SysDictDataTreeVO addChild(SysDictDataTreeVO child) {
        if (child != null) {
            this.children.add(child);
        }
        return this;
    }
    
    /**
     * 添加多个子节点
     */
    public SysDictDataTreeVO addChildren(List<SysDictDataTreeVO> children) {
        if (children != null && !children.isEmpty()) {
            this.children.addAll(children);
        }
        return this;
    }
}