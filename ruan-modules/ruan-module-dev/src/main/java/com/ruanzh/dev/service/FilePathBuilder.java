package com.ruanzh.dev.service;

import cn.hutool.core.util.StrUtil;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 文件路径构建器
 * 负责构建生成文件的路径
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
public class FilePathBuilder {

    /**
     * 构建后端文件路径
     */
    public String buildBackendFilePath(String subPath, String fileName, Map<String, Object> templateData) {
        CodeGeneratorConfig globalConfig = (CodeGeneratorConfig) templateData.get("globalConfig");
        DevTableConfig tableConfig = (DevTableConfig) templateData.get("config");
        String moduleName = (String) templateData.get("moduleName");
        
        // 优先使用表配置中的包名，如果没有则使用全局配置的包名
        String packageName = tableConfig.getPackageName() != null && !tableConfig.getPackageName().trim().isEmpty()
                ? tableConfig.getPackageName()
                : globalConfig.packageName() + "." + moduleName;

        return String.join("/",
                globalConfig.backendRootDir(),
                "ruan-module-" + moduleName,
                "src/main/java",
                packageName.replace(".", "/"),
                subPath,
                fileName
        );
    }

    /**
     * 构建前端文件路径
     */
    public String buildFrontendFilePath(String fileName, Map<String, Object> templateData) {
        CodeGeneratorConfig globalConfig = (CodeGeneratorConfig) templateData.get("globalConfig");
        String moduleName = (String) templateData.get("moduleName");
        String entityName = StrUtil.lowerFirst((String) templateData.get("className"));

        return String.join("/",
                globalConfig.frontendRootDir(),
                moduleName,
                entityName,
                fileName
        );
    }

    /**
     * 构建Next.js路由文件路径
     * 路径格式: ruan-frontend/src/app/(dashboard)/{moduleName}/{entityName}/page.tsx
     */
    public String buildRouteFilePath(Map<String, Object> templateData) {
        CodeGeneratorConfig globalConfig = (CodeGeneratorConfig) templateData.get("globalConfig");
        String moduleName = (String) templateData.get("moduleName");
        String entityName = StrUtil.lowerFirst((String) templateData.get("className"));

        // 从 frontendRootDir 中提取前端项目根目录
        // 例如: "ruan-frontend/src/modules" -> "ruan-frontend"
        String frontendRoot = globalConfig.frontendRootDir();
        String projectRoot = frontendRoot.split("/src/")[0];

        return String.join("/",
                projectRoot,
                "src/app/(dashboard)",
                moduleName,
                entityName,
                "page.tsx"
        );
    }
}