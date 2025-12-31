package com.ruanzh.dev.controller;

import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.service.CodeGeneratorConfigService;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 代码生成器配置控制器
 * 提供代码生成器配置的管理接口
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestController
@Tag(name = "代码生成器配置管理", description = "代码生成器配置的管理接口")
@RequestMapping("/api/dev/code-generator-config")
@RequiredArgsConstructor
public class CodeGeneratorConfigController {

    private final CodeGeneratorConfigService codeGeneratorConfigService;

    /**
     * 获取代码生成器配置
     *
     * @return 配置信息
     */
    @GetMapping
    @Operation(summary = "获取代码生成器配置", description = "获取当前的代码生成器配置")
    public Result<CodeGeneratorConfig> getConfig() {
        try {
            CodeGeneratorConfig config = codeGeneratorConfigService.getConfig();
            return Result.success(config);
        } catch (Exception e) {
            log.error("获取代码生成器配置失败: {}", e.getMessage(), e);
            return Result.error("获取配置失败: " + e.getMessage());
        }
    }

    /**
     * 更新代码生成器配置
     *
     * @param config 配置信息
     * @return 更新后的配置
     */
    @PutMapping
    @Operation(summary = "更新代码生成器配置", description = "更新代码生成器配置")
    public Result<CodeGeneratorConfig> updateConfig(
            @Valid @RequestBody @Parameter(description = "配置信息") CodeGeneratorConfig config) {
        try {
            CodeGeneratorConfig updatedConfig = codeGeneratorConfigService.updateConfig(config);
            return Result.success(updatedConfig);
        } catch (Exception e) {
            log.error("更新代码生成器配置失败: {}", e.getMessage(), e);
            return Result.error("更新配置失败: " + e.getMessage());
        }
    }

    /**
     * 重置为默认配置
     *
     * @return 默认配置
     */
    @PostMapping("/reset")
    @Operation(summary = "重置为默认配置", description = "将代码生成器配置重置为默认值")
    public Result<CodeGeneratorConfig> resetToDefault() {
        try {
            CodeGeneratorConfig defaultConfig = codeGeneratorConfigService.resetToDefault();
            return Result.success(defaultConfig);
        } catch (Exception e) {
            log.error("重置代码生成器配置失败: {}", e.getMessage(), e);
            return Result.error("重置配置失败: " + e.getMessage());
        }
    }
}