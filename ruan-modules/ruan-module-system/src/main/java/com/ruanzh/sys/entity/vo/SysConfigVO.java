package com.ruanzh.sys.entity.vo;

import java.time.LocalDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SysConfigVO 系统配置表视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysConfigVO 系统配置表视图对象")
public record SysConfigVO(
        /* 主键ID */
        @Schema(description = "主键ID")
        UUID id,
        /* 参数名称 */
        @Schema(description = "参数名称")
        String configName,
        /* 参数键名 */
        @Schema(description = "参数键名")
        String configKey,
        /* 参数键值 */
        @Schema(description = "参数键值")
        String configValue,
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
