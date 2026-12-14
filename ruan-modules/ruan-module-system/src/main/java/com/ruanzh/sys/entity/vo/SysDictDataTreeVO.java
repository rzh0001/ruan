package com.ruanzh.sys.entity.vo;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;

/**
 * SysDictDataTreeVO 字典数据表树形视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Schema(description = "SysDictDataTreeVO 字典数据表树形视图对象")
public class SysDictDataTreeVO {

    /**
     * 字典数据ID
     */
    @Schema(description = "字典数据ID")
    private UUID id;

    /**
     * 字典标识
     */
    @Schema(description = "字典标识")
    private String dictCode;

    /**
     * 字典标签
     */
    @Schema(description = "字典标签")
    private String dictLabel;

    /**
     * 字典键值
     */
    @Schema(description = "字典键值")
    private String dictValue;

    /**
     * 上级ID
     */
    @Schema(description = "上级ID")
    private UUID parentId;

    /**
     * 上级字典标签
     */
    @Schema(description = "上级字典标签")
    private String parentLabel;

    /**
     * 显示顺序
     */
    @Schema(description = "显示顺序")
    private Integer sortOrder;

    /**
     * 标签颜色
     */
    @Schema(description = "标签颜色")
    private String tagColor;

    /**
     * 备注
     */
    @Schema(description = "备注")
    private String remark;

    /**
     * 子节点列表
     */
    @Schema(description = "子节点列表")
    private List<SysDictDataTreeVO> children;
}
