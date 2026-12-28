package com.ruanzh.sys.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 应用元数据视图对象。
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "SysAppVO 应用元数据视图对象")
public record SysAppVO(
        @Schema(description = "应用ID")
        UUID id,
        @Schema(description = "应用编码")
        String appCode,
        @Schema(description = "应用名称")
        String appName,
        @Schema(description = "图标")
        String icon,
        @Schema(description = "路径前缀")
        String basePath,
        @Schema(description = "默认落地页")
        String defaultPath,
        @Schema(description = "显示顺序")
        Integer sortOrder,
        @Schema(description = "状态：1启用，0停用")
        Integer status,
        @Schema(description = "创建时间")
        LocalDateTime created,
        @Schema(description = "更新时间")
        LocalDateTime updated,
        @Schema(description = "乐观锁版本")
        Long version
) {
}
