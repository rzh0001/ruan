package com.ruanzh.dev.entity.dto;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 批量生成代码请求
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Schema(description = "批量生成代码请求")
public class BatchGenerateRequest {

    @Schema(description = "表配置ID列表", required = true)
    private List<UUID> tableConfigIds;

    @Schema(description = "生成选项")
    private GenerationOptions options;

    @Schema(description = "是否并行生成", defaultValue = "false")
    private boolean parallel = false;

    @Schema(description = "生成失败时是否继续", defaultValue = "true")
    private boolean continueOnError = true;

    /**
     * 验证请求参数
     */
    public boolean isValid() {
        return tableConfigIds != null && !tableConfigIds.isEmpty();
    }

    /**
     * 获取有效的生成选项
     */
    public GenerationOptions getEffectiveOptions() {
        return options != null ? options : GenerationOptions.createDefault();
    }
}