package com.ruanzh.sys.entity.vo;

import java.time.LocalDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SysDictVO 字典表视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysDictVO 字典表视图对象")
public record SysDictVO(
        /* 字典ID */
        @Schema(description = "字典ID")
        UUID id,
        /* 字典名称 */
        @Schema(description = "字典名称")
        String dictName,
        /* 字典标识 */
        @Schema(description = "字典标识")
        String dictCode,
        /* 字典描述 */
        @Schema(description = "字典描述")
        String description,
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
