package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 字典数据表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "字典数据表")
@Table("sys_dict_data")
public class SysDictData extends BaseEntity {

    /**
     * 字典数据ID
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "字典数据ID")
    private Long id;

    /**
     * 字典类型标识
     */
    @Schema(description = "字典类型标识")
    private String dictType;

    /**
     * 字典标签（显示值）
     */
    @Schema(description = "字典标签（显示值）")
    private String dictLabel;

    /**
     * 字典键值（实际值）
     */
    @Schema(description = "字典键值（实际值）")
    private String dictValue;

    /**
     * 父级字典ID：0表示顶级
     */
    @Schema(description = "父级字典ID：0表示顶级")
    private Long parentId;

    /**
     * 层级路径：如1/2/3
     */
    @Schema(description = "层级路径：如1/2/3")
    private String levelPath;

    /**
     * 显示顺序
     */
    @Schema(description = "显示顺序")
    private Integer sortOrder;

    /**
     * CSS类名
     */
    @Schema(description = "CSS类名")
    private String cssClass;

    /**
     * 列表样式类名
     */
    @Schema(description = "列表样式类名")
    private String listClass;

    /**
     * 是否默认：0-否 1-是
     */
    @Schema(description = "是否默认：0-否 1-是")
    private Integer isDefault;

    /**
     * 状态：0-禁用 1-启用
     */
    @Schema(description = "状态：0-禁用 1-启用")
    private Integer status;

    /**
     * 备注
     */
    @Schema(description = "备注")
    private String remark;

}