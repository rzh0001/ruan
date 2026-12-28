package com.ruanzh.sys.entity.dto;

import com.ruanzh.sys.entity.SysApp;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 应用创建参数。
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "应用创建DTO")
public record SysAppCreateDto(
        @NotBlank(message = "应用编码不能为空")
        @Size(max = 64, message = "应用编码长度不能超过64个字符")
        @Pattern(regexp = "^[a-z0-9][a-z0-9-]*$", message = "应用编码只允许小写字母、数字和连字符")
        @Schema(description = "应用编码")
        String appCode,

        @NotBlank(message = "应用名称不能为空")
        @Size(max = 64, message = "应用名称长度不能超过64个字符")
        @Schema(description = "应用名称")
        String appName,

        @Size(max = 64, message = "图标长度不能超过64个字符")
        @Schema(description = "图标")
        String icon,

        @NotBlank(message = "路径前缀不能为空")
        @Size(max = 128, message = "路径前缀长度不能超过128个字符")
        @Pattern(regexp = "^/.*", message = "路径前缀必须以 / 开头")
        @Schema(description = "路径前缀")
        String basePath,

        @NotBlank(message = "默认落地页不能为空")
        @Size(max = 200, message = "默认落地页长度不能超过200个字符")
        @Pattern(regexp = "^/.*", message = "默认落地页必须以 / 开头")
        @Schema(description = "默认落地页")
        String defaultPath,

        @Schema(description = "显示顺序")
        Integer sortOrder,

        @Schema(description = "状态：1启用，0停用")
        Integer status
) {

    /**
     * 转换为实体对象。
     */
    public SysApp toEntity() {
        SysApp entity = new SysApp();
        entity.setAppCode(appCode);
        entity.setAppName(appName);
        entity.setIcon(icon);
        entity.setBasePath(basePath);
        entity.setDefaultPath(defaultPath);
        entity.setSortOrder(sortOrder == null ? 0 : sortOrder);
        entity.setStatus(status == null ? 1 : status);
        return entity;
    }
}
