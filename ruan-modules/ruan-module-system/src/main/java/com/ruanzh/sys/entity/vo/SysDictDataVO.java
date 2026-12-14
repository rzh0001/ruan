package com.ruanzh.sys.entity.vo;

import java.time.LocalDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SysDictDataVO 字典数据表视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysDictDataVO 字典数据表视图对象")
public record SysDictDataVO(
        /* 字典数据ID */
        @Schema(description = "字典数据ID")
        UUID id,
        /* 字典标识 */
        @Schema(description = "字典标识")
        String dictCode,
        /* 字典标签 */
        @Schema(description = "字典标签")
        String dictLabel,
        /* 字典键值 */
        @Schema(description = "字典键值")
        String dictValue,
        /* 上级ID：0表示顶级 */
        @Schema(description = "上级ID：0表示顶级")
        UUID parentId,
        /* 上级标签 */
        @Schema(description = "上级标签")
        String parentLabel,
        /* 显示顺序 */
        @Schema(description = "显示顺序")
        Integer sortOrder,
        /* 标签颜色 */
        @Schema(description = "标签颜色")
        String tagColor,
        /* 备注 */
        @Schema(description = "备注")
        String remark,
        /* 创建时间 */
        @Schema(description = "创建时间")
        LocalDateTime created,
        /* 更新时间 */
        @Schema(description = "更新时间")
        LocalDateTime updated,
        /* 乐观锁版本 */
        @Schema(description = "乐观锁版本")
        Long version
) {
}
