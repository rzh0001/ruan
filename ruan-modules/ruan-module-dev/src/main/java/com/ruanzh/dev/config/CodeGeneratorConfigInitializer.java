package com.ruanzh.dev.config;

import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.service.CodeGeneratorConfigService;
import com.ruanzh.sys.service.SysConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 代码生成器配置初始化器
 * 应用启动时检查并初始化代码生成器配置
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class CodeGeneratorConfigInitializer implements ApplicationRunner {

    private final SysConfigService sysConfigService;
    private final CodeGeneratorConfigService codeGeneratorConfigService;
    
    // 配置常量
    private static final String MODULE = "code-generator";
    private static final String GROUP = "config";

    public CodeGeneratorConfigInitializer(SysConfigService sysConfigService, 
                                        CodeGeneratorConfigService codeGeneratorConfigService) {
        this.sysConfigService = sysConfigService;
        this.codeGeneratorConfigService = codeGeneratorConfigService;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("开始初始化代码生成器配置...");
        
        try {
            // 检查是否存在代码生成器配置
            Map<String, String> configMap = sysConfigService.getConfigMapByModuleAndGroup(MODULE, GROUP);
            
            if (configMap.isEmpty()) {
                log.info("未找到代码生成器配置，开始创建默认配置...");
                
                // 创建默认配置
                CodeGeneratorConfig defaultConfig = CodeGeneratorConfig.createDefault();
                codeGeneratorConfigService.updateConfig(defaultConfig);
                
                log.info("代码生成器默认配置创建完成");
            } else {
                log.info("代码生成器配置已存在，配置项数量: {}", configMap.size());
                
                // 验证配置完整性
                validateConfigCompleteness(configMap);
            }
            
        } catch (Exception e) {
            log.error("初始化代码生成器配置时发生错误", e);
        }
        
        log.info("代码生成器配置初始化完成");
    }
    
    /**
     * 验证配置完整性
     * 如果缺少某些配置项，则补充默认值
     */
    private void validateConfigCompleteness(Map<String, String> configMap) {
        String[] requiredConfigs = {
            "author", "packageName", "entityBase", "backendRootDir",
            "entityPath", "mapperPath", "servicePath", "controllerPath", "frontendRootDir"
        };
        
        boolean needUpdate = false;
        
        for (String configKey : requiredConfigs) {
            if (!configMap.containsKey(configKey) || configMap.get(configKey) == null) {
                log.warn("缺少配置项: {}，将使用默认值", configKey);
                needUpdate = true;
            }
        }
        
        if (needUpdate) {
            log.info("检测到配置不完整，正在补充缺失的配置项...");
            CodeGeneratorConfig defaultConfig = CodeGeneratorConfig.createDefault();
            codeGeneratorConfigService.updateConfig(defaultConfig);
            log.info("配置补充完成");
        }
    }
}