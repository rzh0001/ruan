package com.ruanzh.dev.controller;

import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.entity.dto.GlobalConfigUpdateDto;
import com.ruanzh.dev.service.biz.CodeGenConfigBizService;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 开发工具全局配置控制器
 *
 * @author ruanzh
 * @since 1.0
 */
@Tag(name = "开发工具全局配置")
@RestController
@RequestMapping("/api/dev/globalConfig")
public class DevGlobalConfigController {

    private final CodeGenConfigBizService configBizService;

    public DevGlobalConfigController(CodeGenConfigBizService configBizService) {
        this.configBizService = configBizService;
    }

    /**
     * 获取全局配置
     */
    @Operation(summary = "获取全局配置")
    @GetMapping
    public Result<DevGlobalConfig> getGlobalConfig() {
        DevGlobalConfig config = configBizService.getGlobalConfig();
        return Result.success(config);
    }

    /**
     * 更新全局配置
     */
    @Operation(summary = "更新全局配置")
    @PutMapping
    public Result<DevGlobalConfig> updateGlobalConfig(@Valid @RequestBody GlobalConfigUpdateDto updateDto) {
        DevGlobalConfig config = configBizService.updateGlobalConfig(updateDto);
        return Result.success(config);
    }

    /**
     * 重置为默认配置
     */
    @Operation(summary = "重置为默认配置")
    @PostMapping("/reset")
    public Result<DevGlobalConfig> resetToDefault() {
        // 创建默认配置DTO
        GlobalConfigUpdateDto defaultConfig = new GlobalConfigUpdateDto(
            "ruanzh",                                    // defaultAuthor
            "1.0",                                      // defaultVersion
            "com.ruanzh",                               // backendBasePackage
            "com.ruanzh.base.BaseEntity",               // backendBaseEntity
            "com.ruanzh.base.BaseController",           // backendBaseController
            "com.ruanzh.base.BaseService",              // backendBaseService
            1,                                          // backendEnable
            1,                                          // backendUseLombok
            1,                                          // backendUseSwagger
            1,                                          // backendUseValidation
            1,                                          // backendUseRecordDto
            "ruan-modules",                             // backendModulesPath
            1,                                          // frontendEnable
            "ruan-frontend/src/modules",                // frontendModulesPath
            "id,created,created_by,updated,updated_by,version"  // frontendExcludeColumns
        );
        
        DevGlobalConfig config = configBizService.updateGlobalConfig(defaultConfig);
        return Result.success(config);
    }
}