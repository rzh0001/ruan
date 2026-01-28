package com.ruanzh.dev.service;

import cn.hutool.core.util.StrUtil;
import com.ruanzh.dev.entity.dto.GeneratedFile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 代码生成器服务
 * 负责生成各种类型的代码文件
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CodeGeneratorService {

    private final TemplateEngineManager templateEngineManager;
    private final FilePathBuilder filePathBuilder;

    /**
     * 生成实体类
     */
    public GeneratedFile generateEntity(Map<String, Object> templateData) {
        String className = (String) templateData.get("className");
        String content = templateEngineManager.renderBackendTemplate("entity.tpl", templateData);
        String fileName = className + ".java";
        String filePath = filePathBuilder.buildBackendFilePath("entity", fileName, templateData);

        return new GeneratedFile(fileName, filePath, content, "java");
    }

    /**
     * 生成DTO类
     */
    public List<GeneratedFile> generateDTOs(Map<String, Object> templateData) {
        List<GeneratedFile> files = new ArrayList<>();
        String className = (String) templateData.get("className");

        // CreateDto
        String createContent = templateEngineManager.renderBackendTemplate("dto/createDto.tpl", templateData);
        files.add(new GeneratedFile(
                className + "CreateDto.java",
                filePathBuilder.buildBackendFilePath("entity/dto", className + "CreateDto.java", templateData),
                createContent,
                "java"
        ));

        // UpdateDto
        String updateContent = templateEngineManager.renderBackendTemplate("dto/updateDto.tpl", templateData);
        files.add(new GeneratedFile(
                className + "UpdateDto.java",
                filePathBuilder.buildBackendFilePath("entity/dto", className + "UpdateDto.java", templateData),
                updateContent,
                "java"
        ));

        // QueryDto
        String queryContent = templateEngineManager.renderBackendTemplate("dto/queryDto.tpl", templateData);
        files.add(new GeneratedFile(
                className + "QueryDto.java",
                filePathBuilder.buildBackendFilePath("entity/dto", className + "QueryDto.java", templateData),
                queryContent,
                "java"
        ));

        return files;
    }

    /**
     * 生成控制器
     */
    public GeneratedFile generateController(Map<String, Object> templateData) {
        String controllerName = (String) templateData.get("controllerName");
        String content = templateEngineManager.renderBackendTemplate("controller.tpl", templateData);
        String fileName = controllerName + ".java";
        String filePath = filePathBuilder.buildBackendFilePath("controller", fileName, templateData);

        return new GeneratedFile(fileName, filePath, content, "java");
    }

    /**
     * 生成服务层
     */
    public List<GeneratedFile> generateService(Map<String, Object> templateData) {
        List<GeneratedFile> files = new ArrayList<>();
        String serviceName = (String) templateData.get("serviceName");
        String serviceImplName = (String) templateData.get("serviceImplName");
        String className = (String) templateData.get("className");
        Boolean isTreeType = (Boolean) templateData.get("isTreeType");

        // Service接口
        String serviceContent = templateEngineManager.renderBackendTemplate("service.tpl", templateData);
        files.add(new GeneratedFile(
                serviceName + ".java",
                filePathBuilder.buildBackendFilePath("service", serviceName + ".java", templateData),
                serviceContent,
                "java"
        ));

        // ServiceImpl实现
        String serviceImplContent = templateEngineManager.renderBackendTemplate("serviceImpl.tpl", templateData);
        files.add(new GeneratedFile(
                serviceImplName + ".java",
                filePathBuilder.buildBackendFilePath("service/impl", serviceImplName + ".java", templateData),
                serviceImplContent,
                "java"
        ));

        // 如果是树形结构，生成TreeVO
        Boolean isTreeStructure = (Boolean) templateData.get("isTreeStructure");
        if (Boolean.TRUE.equals(isTreeStructure)) {
            String treeVOContent = templateEngineManager.renderBackendTemplate("vo/treeVO.tpl", templateData);
            String treeVOName = className + "TreeVO";
            files.add(new GeneratedFile(
                    treeVOName + ".java",
                    filePathBuilder.buildBackendFilePath("entity/vo", treeVOName + ".java", templateData),
                    treeVOContent,
                    "java"
            ));
        }

        return files;
    }

    /**
     * 生成Mapper
     */
    public GeneratedFile generateMapper(Map<String, Object> templateData) {
        String mapperName = (String) templateData.get("mapperName");
        String content = templateEngineManager.renderBackendTemplate("mapper.tpl", templateData);
        String fileName = mapperName + ".java";
        String filePath = filePathBuilder.buildBackendFilePath("dao", fileName, templateData);

        return new GeneratedFile(fileName, filePath, content, "java");
    }

    /**
     * 生成前端代码
     */
    public List<GeneratedFile> generateFrontendCode(Map<String, Object> templateData, com.ruanzh.dev.entity.dto.GenerationOptions options) {
        List<GeneratedFile> files = new ArrayList<>();

        String entityName = StrUtil.lowerFirst((String) templateData.get("className"));
        String componentName = (String) templateData.get("className");
        Boolean isTreeStructure = (Boolean) templateData.get("isTreeStructure");

        // 1. 类型定义文件
        if (options.isGenFrontendTypes()) {
            String typesContent = templateEngineManager.renderFrontendTemplate("types.tpl", templateData);
            files.add(new GeneratedFile(
                    entityName + ".types.ts",
                    filePathBuilder.buildFrontendFilePath(entityName + ".types.ts", templateData),
                    typesContent,
                    "typescript"
            ));
        }

        // 2. API服务文件
        if (options.isGenFrontendApi()) {
            String apiContent = templateEngineManager.renderFrontendTemplate("api.tpl", templateData);
            files.add(new GeneratedFile(
                    entityName + ".api.ts",
                    filePathBuilder.buildFrontendFilePath(entityName + ".api.ts", templateData),
                    apiContent,
                    "typescript"
            ));
        }

        // 3. 类型定义文件
        if (options.isGenFrontendTypes()) {
            String typesContent = templateEngineManager.renderFrontendTemplate("types.tpl", templateData);
            files.add(new GeneratedFile(
                    entityName + ".types.ts",
                    filePathBuilder.buildFrontendFilePath(entityName + ".types.ts", templateData),
                    typesContent,
                    "typescript"
            ));
        }

        // 4. Hooks文件
        if (options.isGenFrontendHooks()) {
            String hooksContent = templateEngineManager.renderFrontendTemplate("hooks.tpl", templateData);
            files.add(new GeneratedFile(
                    entityName + ".hooks.ts",
                    filePathBuilder.buildFrontendFilePath(entityName + ".hooks.ts", templateData),
                    hooksContent,
                    "typescript"
            ));
        }

        // 5. 表单组件
        if (options.isGenFrontendForm()) {
            String formContent = templateEngineManager.renderFrontendTemplate("form.tpl", templateData);
            files.add(new GeneratedFile(
                    componentName + "Form.tsx",
                    filePathBuilder.buildFrontendFilePath(componentName + "Form.tsx", templateData),
                    formContent,
                    "typescript"
            ));
        }

        // 6. 页面组件（包含列表面板、页面组件、路由页面、树形面板、索引文件）
        if (options.isGenFrontendPages()) {
            // ListPanel组件
            String listPanelContent = templateEngineManager.renderFrontendTemplate("listPanel.tpl", templateData);
            files.add(new GeneratedFile(
                    componentName + "ListPanel.tsx",
                    filePathBuilder.buildFrontendFilePath(componentName + "ListPanel.tsx", templateData),
                    listPanelContent,
                    "typescript"
            ));

            // TreePanel组件（仅在树形结构时生成）
            if (isTreeStructure != null && isTreeStructure) {
                String treePanelContent = templateEngineManager.renderFrontendTemplate("treePanel.tpl", templateData);
                files.add(new GeneratedFile(
                        componentName + "TreePanel.tsx",
                        filePathBuilder.buildFrontendFilePath(componentName + "TreePanel.tsx", templateData),
                        treePanelContent,
                        "typescript"
                ));
            }

            // 页面组件
            String pageContent = templateEngineManager.renderFrontendTemplate("page.tpl", templateData);
            files.add(new GeneratedFile(
                    componentName + "Page.tsx",
                    filePathBuilder.buildFrontendFilePath(componentName + "Page.tsx", templateData),
                    pageContent,
                    "typescript"
            ));

            // Next.js路由页面文件
            String routePageContent = templateEngineManager.renderFrontendTemplate("route-page.tpl", templateData);
            files.add(new GeneratedFile(
                    "page.tsx",
                    filePathBuilder.buildRouteFilePath(templateData),
                    routePageContent,
                    "typescript"
            ));

            // 模块导出索引文件
            String indexContent = templateEngineManager.renderFrontendTemplate("index.tpl", templateData);
            files.add(new GeneratedFile(
                    "index.ts",
                    filePathBuilder.buildFrontendFilePath("index.ts", templateData),
                    indexContent,
                    "typescript"
            ));
        }

        return files;
    }

    /**
     * 生成前端代码（兼容旧版本，默认生成所有文件）
     */
    public List<GeneratedFile> generateFrontendCode(Map<String, Object> templateData) {
        // 创建默认选项，生成所有前端文件
        com.ruanzh.dev.entity.dto.GenerationOptions defaultOptions = com.ruanzh.dev.entity.dto.GenerationOptions.createFrontendOnly();
        return generateFrontendCode(templateData, defaultOptions);
    }
}