package com.ruanzh.dev.service;

import cn.hutool.core.util.StrUtil;
import com.jfinal.template.Engine;
import com.jfinal.template.Template;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.entity.dto.GeneratedFile;
import com.ruanzh.dev.entity.dto.GenerationOptions;
import com.ruanzh.dev.entity.dto.GenerationResult;
import com.ruanzh.dev.template.TemplateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 代码生成引擎核心服务
 * 负责根据配置生成各类代码文件
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CodeGenerationEngine {

    private final DevTableConfigService tableConfigService;
    private final DevColumnConfigService columnConfigService;
    private final CodeGeneratorConfigService configService;
    private final ResourceLoader resourceLoader;

    /**
     * 初始化Enjoy模板引擎
     */
    private Engine initEnjoyEngine() {
        // 检查引擎是否已经存在，如果存在就直接返回
        try {
            Engine existingEngine = Engine.use("codeGen");
            log.debug("使用已存在的Enjoy引擎实例");
            return existingEngine;
        } catch (Exception e) {
            // 引擎不存在，创建新的
            log.debug("创建新的Enjoy引擎实例: {}", e.getMessage());
        }

        Engine engine = Engine.create("codeGen");

        // 使用类路径资源工厂，这样在JAR包中也能正常工作
        engine.setToClassPathSourceFactory();

        // 添加共享方法
        engine.addSharedMethod(new TemplateUtils());

        // 设置开发模式（生产环境应该关闭）
        engine.setDevMode(true);

        // 测试模板文件是否存在
        try {
            log.info("测试模板文件可访问性...");
            // 尝试列出可用的模板资源
            ClassPathResource resource = new ClassPathResource("templates/frontend-generator/backend/entity.tpl");
            log.info("Entity模板文件存在: {}", resource.exists());
            if (resource.exists()) {
                log.info("Entity模板文件路径: {}", resource.getURI());
            }
        } catch (Exception ex) {
            log.warn("检查模板文件时出错: {}", ex.getMessage());
        }

        return engine;
    }

    /**
     * 生成代码
     *
     * @param configId 表配置ID
     * @param options  生成选项
     * @return 生成结果
     */
    public GenerationResult generateCode(Long configId,
                                         GenerationOptions options) {
        log.info("开始生成代码，配置ID: {}, 选项: {}", configId, options);

        try {
            // 1. 先生成代码内容（不写入文件）
            GenerationResult result = generateCodeInternal(configId, options);

            if (!result.isSuccess()) {
                return result;
            }

            // 2. 写入文件到磁盘（默认覆盖已有文件）
            writeFilesToDisk(result.getFiles(), options.isOverwrite());
            log.info("文件已写入磁盘，共 {} 个文件", result.getFiles().size());

            result.setMessage("代码生成成功，共生成 " + result.getFiles().size() + " 个文件");
            return result;

        } catch (Exception e) {
            log.error("代码生成失败，配置ID: {}", configId, e);

            GenerationResult result = new GenerationResult();
            result.setSuccess(false);
            result.setMessage("代码生成失败: " + e.getMessage());
            result.setGeneratedAt(LocalDateTime.now());

            return result;
        }
    }

    /**
     * 预览代码
     *
     * @param configId 表配置ID
     * @param options  生成选项
     * @return 代码预览内容（文件名 -> 代码内容）
     */
    public Map<String, String> previewCode(Long configId,
                                           GenerationOptions options) {
        log.info("开始预览代码，配置ID: {}", configId);

        try {
            // 生成代码但不写入文件
            GenerationResult result = generateCodeInternal(configId, options);

            if (!result.isSuccess()) {
                throw new RuntimeException(result.getMessage());
            }

            // 转换为预览格式
            Map<String, String> preview = new HashMap<>();
            for (GeneratedFile file : result.getFiles()) {
                preview.put(file.getFileName(), file.getContent());
            }

            log.info("代码预览完成，文件数: {}", preview.size());
            return preview;

        } catch (Exception e) {
            log.error("代码预览失败，配置ID: {}", configId, e);
            throw new RuntimeException("代码预览失败: " + e.getMessage(), e);
        }
    }

    /**
     * 预览代码（包含文件路径信息）
     *
     * @param configId 表配置ID
     * @param options  生成选项
     * @return 生成的文件列表（包含文件名、路径和内容）
     */
    public List<GeneratedFile> previewCodeWithPath(Long configId,
                                                   GenerationOptions options) {
        log.info("开始预览代码（包含路径），配置ID: {}", configId);

        try {
            // 生成代码但不写入文件
            GenerationResult result = generateCodeInternal(configId, options);

            if (!result.isSuccess()) {
                throw new RuntimeException(result.getMessage());
            }

            log.info("代码预览完成，文件数: {}", result.getFiles().size());
            return result.getFiles();

        } catch (Exception e) {
            log.error("代码预览失败，配置ID: {}", configId, e);
            throw new RuntimeException("代码预览失败: " + e.getMessage(), e);
        }
    }

    /**
     * 生成代码（内部方法）- 只生成内容，不写入文件
     *
     * @param configId 表配置ID
     * @param options  生成选项
     * @return 生成结果
     */
    private GenerationResult generateCodeInternal(Long configId,
                                                  GenerationOptions options) {
        log.info("开始生成代码内容，配置ID: {}, 选项: {}", configId, options);

        try {
            // 1. 加载配置
            DevTableConfig tableConfig = tableConfigService.getEntityById(configId);
            if (tableConfig == null) {
                throw new IllegalArgumentException("表配置不存在: " + configId);
            }

            List<DevColumnConfig> columnConfigs = columnConfigService.getByConfigId(configId);
            CodeGeneratorConfig globalConfig = configService.getConfig();

            // 2. 构建模板数据
            Map<String, Object> templateData = buildTemplateData(tableConfig, columnConfigs, globalConfig);

            // 3. 生成各类文件
            GenerationResult result = new GenerationResult();
            result.setTableName(tableConfig.getTableName());
            result.setModuleName(tableConfig.getModuleName());
            result.setGeneratedAt(LocalDateTime.now());

            List<GeneratedFile> files = new ArrayList<>();

            // 生成后端代码
            if (options.isGenEntity()) {
                files.add(generateEntity(templateData));
            }

            if (options.isGenDto()) {
                files.addAll(generateDTOs(templateData));
            }

            if (options.isGenController()) {
                files.add(generateController(templateData));
            }

            if (options.isGenService()) {
                files.addAll(generateService(templateData));
            }

            if (options.isGenMapper()) {
                files.add(generateMapper(templateData));
            }

            // 生成前端代码
            if (options.isGenFrontend()) {
                files.addAll(generateFrontendCode(templateData));
            }

            result.setFiles(files);
            result.setSuccess(true);
            result.setMessage("代码生成成功，共生成 " + files.size() + " 个文件");

            log.info("代码内容生成完成，表: {}, 生成文件数: {}", tableConfig.getTableName(), files.size());
            return result;

        } catch (Exception e) {
            log.error("代码生成失败，配置ID: {}", configId, e);

            GenerationResult result = new GenerationResult();
            result.setSuccess(false);
            result.setMessage("代码生成失败: " + e.getMessage());
            result.setGeneratedAt(LocalDateTime.now());

            return result;
        }
    }

    /**
     * 构建模板数据
     */
    private Map<String, Object> buildTemplateData(DevTableConfig tableConfig,
                                                  List<DevColumnConfig> columnConfigs,
                                                  CodeGeneratorConfig globalConfig) {
        Map<String, Object> data = new HashMap<>();

        // 基础配置
        data.put("config", tableConfig);
        data.put("globalConfig", globalConfig);
        data.put("fields", columnConfigs);

        // 表信息
        data.put("tableName", tableConfig.getTableName());
        data.put("tableComment", tableConfig.getTableComment());
        data.put("className", tableConfig.getClassName());
        data.put("moduleName", tableConfig.getModuleName());
        data.put("functionName", tableConfig.getFunctionName());

        // 包名信息：优先使用表配置中的包名，如果没有则使用全局配置的包名
        String packageName = tableConfig.getPackageName() != null && !tableConfig.getPackageName().trim().isEmpty()
                ? tableConfig.getPackageName()
                : globalConfig.packageName();
        data.put("basePackage", packageName);
        data.put("entityPackage", packageName + ".entity");
        data.put("controllerPackage", packageName + ".controller");
        data.put("servicePackage", packageName + ".service");
        data.put("mapperPackage", packageName + ".dao");
        data.put("dtoPackage", packageName + ".entity.dto");

        // entity.tpl模板需要的包名
        data.put("entityPackageName", packageName + ".entity");

        // 类名信息
        data.put("entityName", StrUtil.lowerFirst(tableConfig.getClassName()));
        data.put("entityClassName", tableConfig.getClassName());  // entity.tpl模板需要
        data.put("controllerName", tableConfig.getClassName() + "Controller");
        data.put("serviceName", tableConfig.getClassName() + "Service");
        data.put("serviceImplName", tableConfig.getClassName() + "ServiceImpl");
        data.put("mapperName", tableConfig.getClassName() + "Mapper");

        // entity.tpl模板需要的配置对象
        data.put("entityConfig", createEntityConfig());
        data.put("javadocConfig", createJavadocConfig(globalConfig));
        data.put("table", createTableObject(tableConfig, columnConfigs));
        data.put("isBase", false);

        // 其他模板需要的配置对象
        data.put("packageConfig", createPackageConfig(globalConfig, tableConfig));
        data.put("controllerConfig", createControllerConfig());
        data.put("serviceImplConfig", createServiceImplConfig());
        data.put("mapperConfig", createMapperConfig());

        // 分类字段
        List<DevColumnConfig> queryFields = columnConfigs.stream()
                                                         .filter(f -> f.getIsQueryField() == 1)
                                                         .collect(Collectors.toList())
                ;
        data.put("queryFields", queryFields);

        List<DevColumnConfig> listFields = columnConfigs.stream()
                                                        .filter(f -> f.getIsListShow() == 1)
                                                        .collect(Collectors.toList())
                ;
        data.put("listFields", listFields);

        List<DevColumnConfig> formFields = columnConfigs.stream()
                                                        .filter(f -> !isAuditField(f.getColumnName()) && !f.getIsPrimaryKey().equals(1))
                                                        .collect(Collectors.toList())
                ;
        data.put("formFields", formFields);

        List<DevColumnConfig> requiredFields = columnConfigs.stream()
                                                            .filter(f -> f.getIsRequired() == 1)
                                                            .collect(Collectors.toList())
                ;
        data.put("requiredFields", requiredFields);

        List<DevColumnConfig> dictFields = columnConfigs.stream()
                                                        .filter(f -> StrUtil.isNotBlank(f.getDictCode()))
                                                        .collect(Collectors.toList())
                ;
        data.put("dictFields", dictFields);

        // 树形结构配置
        data.put("isTreeStructure", tableConfig.getIsTree() != null && tableConfig.getIsTree() == 1);
        if (tableConfig.getIsTree() != null && tableConfig.getIsTree() == 1) {
            // 从列配置中查找对应的Java字段名
            String treeNodeFieldDb = tableConfig.getTreeNodeField();
            String treeNameFieldDb = tableConfig.getTreeNameField();
            String treeCodeFieldDb = tableConfig.getTreeCodeField();
            
            // 查找对应的Java字段名
            String parentIdField = findJavaFieldName(columnConfigs, treeNodeFieldDb);
            String treeNameField = findJavaFieldName(columnConfigs, treeNameFieldDb);
            String treeCodeField = treeCodeFieldDb != null ? findJavaFieldName(columnConfigs, treeCodeFieldDb) : null;
            
            data.put("parentIdField", parentIdField);
            data.put("treeNameField", treeNameField);
            data.put("treeCodeField", treeCodeField);
            data.put("treeSortField", null); // 当前实体类中没有这个字段
        }

        // 时间信息
        data.put("author", globalConfig.author());
        data.put("date", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        data.put("datetime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        // 工具方法
        data.put("StringUtils", new TemplateUtils());
        data.put("hasText", (java.util.function.Function<String, Boolean>) StrUtil::isNotBlank);
        data.put("isEmpty", (java.util.function.Function<String, Boolean>) StrUtil::isBlank);
        data.put("lowerFirst", (java.util.function.Function<String, String>) StrUtil::lowerFirst);
        data.put("upperFirst", (java.util.function.Function<String, String>) StrUtil::upperFirst);
        data.put("firstCharToLowerCase", (java.util.function.Function<String, String>) StrUtil::lowerFirst);
        data.put("camelToUnderline", (java.util.function.Function<String, String>) StrUtil::toUnderlineCase);

        // 前端模板专用工具方法
        data.put("mapJavaTypeToTS", (java.util.function.Function<String, String>) TemplateUtils::mapJavaTypeToTS);
        data.put("generateZodValidation", (java.util.function.Function<Object, String>) TemplateUtils::generateZodValidation);
        data.put("getDefaultValue", (java.util.function.Function<Object, String>) TemplateUtils::getDefaultValue);
        data.put("getDisplayField", (java.util.function.Supplier<String>) TemplateUtils::getDisplayField);

        // Controller模板需要的变量
        data.put("withSwagger", false); // 暂时禁用 Swagger
        data.put("enableValidate", true); // 启用验证
        data.put("isTreeType", tableConfig.getIsTree() != null && tableConfig.getIsTree() == 1);

        return data;
    }

    /**
     * 创建实体配置对象
     */
    private EntityConfigWrapper createEntityConfig() {
        return new EntityConfigWrapper();
    }

    /**
     * 创建Javadoc配置对象
     */
    private JavadocConfigWrapper createJavadocConfig(CodeGeneratorConfig globalConfig) {
        return new JavadocConfigWrapper(globalConfig.author());
    }

    /**
     * 创建表对象
     */
    private TableWrapper createTableObject(DevTableConfig tableConfig,
                                           List<DevColumnConfig> columnConfigs) {
        return new TableWrapper(tableConfig, columnConfigs);
    }

    /**
     * 创建包配置对象
     */
    private PackageConfigWrapper createPackageConfig(CodeGeneratorConfig globalConfig,
                                                     DevTableConfig tableConfig) {
        return new PackageConfigWrapper(globalConfig, tableConfig);
    }

    /**
     * 创建控制器配置对象
     */
    private ControllerConfigWrapper createControllerConfig() {
        return new ControllerConfigWrapper();
    }

    /**
     * 创建ServiceImpl配置对象
     */
    private ServiceImplConfigWrapper createServiceImplConfig() {
        return new ServiceImplConfigWrapper();
    }

    /**
     * 创建Mapper配置对象
     */
    private MapperConfigWrapper createMapperConfig() {
        return new MapperConfigWrapper();
    }

    /**
     * 实体配置包装器
     */
    public static class EntityConfigWrapper {
        public boolean isWithLombok() {
            return true;
        }

        public boolean isWithSwagger() {
            return true;
        }

        public SwaggerVersionWrapper getSwaggerVersion() {
            return new SwaggerVersionWrapper();
        }

        public boolean isWithActiveRecord() {
            return false;
        }

        public int getJdkVersion() {
            return 25;
        }

        public boolean isLombokAllArgsConstructorEnable() {
            return true;
        }

        public boolean isLombokNoArgsConstructorEnable() {
            return true;
        }

        public String getSuperClass(Object table) {
            return "BaseEntity";
        }
    }

    /**
     * Swagger版本包装器
     */
    public static class SwaggerVersionWrapper {
        public String getName() {
            return "DOC";
        }
    }

    /**
     * Javadoc配置包装器
     */
    public static class JavadocConfigWrapper {
        private String author;

        public JavadocConfigWrapper(String author) {
            this.author = author;
        }

        public String getAuthor() {
            return author;
        }

        public String getSince() {
            return "1.0";
        }

        public String formatColumnComment(String comment) {
            return comment;
        }
    }

    /**
     * 表包装器
     */
    public static class TableWrapper {
        private DevTableConfig tableConfig;
        private List<DevColumnConfig> columnConfigs;

        public TableWrapper(DevTableConfig tableConfig,
                            List<DevColumnConfig> columnConfigs) {
            this.tableConfig = tableConfig;
            this.columnConfigs = columnConfigs;
        }

        public List<String> buildImports(boolean isBase) {
            List<String> imports = new ArrayList<>();
            imports.add("lombok.Data");
            imports.add("lombok.Builder");
            imports.add("lombok.experimental.Accessors");

            // 根据字段类型添加必要的导入
            for (DevColumnConfig column : columnConfigs) {
                String javaType = column.getJavaType();
                if ("LocalDateTime".equals(javaType)) {
                    imports.add("java.time.LocalDateTime");
                } else if ("LocalDate".equals(javaType)) {
                    imports.add("java.time.LocalDate");
                } else if ("BigDecimal".equals(javaType)) {
                    imports.add("java.math.BigDecimal");
                }
            }

            return imports;
        }

        public String getComment() {
            return tableConfig.getTableComment();
        }

        public String buildTableAnnotation() {
            return "@Table(\"" + tableConfig.getTableName() + "\")";
        }

        public String buildExtends(boolean isBase) {
            return " extends BaseEntity";
        }

        public ColumnWrapper getPrimaryKey() {
            DevColumnConfig pkColumn = columnConfigs.stream()
                                                    .filter(col -> col.getIsPrimaryKey() == 1)
                                                    .findFirst()
                                                    .orElse(columnConfigs.get(0))
                    ; // 如果没有主键，使用第一个字段
            return new ColumnWrapper(pkColumn);
        }

        public String buildEntityClassName() {
            return tableConfig.getClassName();
        }

        public String buildControllerClassName() {
            return tableConfig.getClassName() + "Controller";
        }

        public String buildServiceClassName() {
            return tableConfig.getClassName() + "Service";
        }

        public String buildServiceImplClassName() {
            return tableConfig.getClassName() + "ServiceImpl";
        }

        public String buildMapperClassName() {
            return tableConfig.getClassName() + "Mapper";
        }

        public String buildControllerRequestMappingPrefix() {
            return "/api";
        }

        public MockGlobalConfig getGlobalConfig() {
            return new MockGlobalConfig();
        }

        public List<ColumnWrapper> getColumns() {
            List<ColumnWrapper> columns = new ArrayList<>();
            for (DevColumnConfig columnConfig : columnConfigs) {
                columns.add(new ColumnWrapper(columnConfig));
            }
            return columns;
        }
    }

    /**
     * 模拟全局配置类
     */
    public static class MockGlobalConfig {
        public boolean isServiceGenerateEnable() {
            return true;
        }
    }

    /**
     * 列包装器
     */
    public static class ColumnWrapper {
        private DevColumnConfig columnConfig;

        public ColumnWrapper(DevColumnConfig columnConfig) {
            this.columnConfig = columnConfig;
        }

        public String getProperty() {
            return columnConfig.getJavaFieldName();
        }

        public String getPropertySimpleType() {
            return columnConfig.getJavaType();
        }

        public String getComment() {
            return columnConfig.getColumnComment();
        }

        public String getPropertyDefaultValue() {
            return null;
        }

        public String buildAnnotations() {
            if (columnConfig.getIsPrimaryKey() == 1) {
                return "@Id";
            }
            return "";
        }

        public String getGetterMethod() {
            String fieldName = columnConfig.getJavaFieldName();
            return "get" + StrUtil.upperFirst(fieldName);
        }

        public String getSetterMethod() {
            String fieldName = columnConfig.getJavaFieldName();
            return "set" + StrUtil.upperFirst(fieldName);
        }

        public boolean isPrimaryKey() {
            return columnConfig.getIsPrimaryKey() == 1;
        }

        public String getName() {
            return columnConfig.getColumnName();
        }
    }

    /**
     * 包配置包装器
     */
    public static class PackageConfigWrapper {
        private CodeGeneratorConfig globalConfig;
        private DevTableConfig tableConfig;
        private String basePackage;

        public PackageConfigWrapper(CodeGeneratorConfig globalConfig,
                                    DevTableConfig tableConfig) {
            this.globalConfig = globalConfig;
            this.tableConfig = tableConfig;
            // 优先使用表配置中的包名，如果没有则使用全局配置的包名
            this.basePackage = tableConfig.getPackageName() != null && !tableConfig.getPackageName().trim().isEmpty()
                    ? tableConfig.getPackageName()
                    : globalConfig.packageName();
        }

        public String getServicePackage() {
            return basePackage + ".service";
        }

        public String getEntityPackage() {
            return basePackage + ".entity";
        }

        public String getServiceImplPackage() {
            return basePackage + ".service.impl";
        }

        public String getMapperPackage() {
            return basePackage + ".dao";
        }

        public String getControllerPackage() {
            return basePackage + ".controller";
        }
    }

    /**
     * 控制器配置包装器
     */
    public static class ControllerConfigWrapper {
        public String getSuperClass() {
            return "BaseController";
        }

        public String buildSuperClassImport() {
            return "com.ruanzh.base.BaseController";
        }

        public String buildSuperClassName() {
            return "BaseController";
        }

        public boolean isRestStyle() {
            return true; // 默认使用 @RestController
        }

        public boolean getRestStyle() {
            return isRestStyle();
        }
    }

    /**
     * ServiceImpl配置包装器
     */
    public static class ServiceImplConfigWrapper {
        public boolean getCacheExample() {
            return false;
        }
    }

    /**
     * Mapper配置包装器
     */
    public static class MapperConfigWrapper {
        public boolean isMapperAnnotation() {
            return true;
        }

        public String buildSuperClassImport() {
            return "com.mybatisflex.core.BaseMapper";
        }

        public String buildSuperClassName() {
            return "BaseMapper";
        }
    }

    /**
     * 生成实体类
     */
    private GeneratedFile generateEntity(Map<String, Object> templateData) {
        String className = (String) templateData.get("className");
        String content = renderTemplate("entity.tpl", templateData);
        String fileName = className + ".java";
        String filePath = buildFilePath("entity", fileName, templateData);

        return new GeneratedFile(fileName, filePath, content, "java");
    }

    /**
     * 生成DTO类
     */
    private List<GeneratedFile> generateDTOs(Map<String, Object> templateData) {
        List<GeneratedFile> files = new ArrayList<>();
        String className = (String) templateData.get("className");

        // CreateDto
        String createContent = renderTemplate("dto/createDto.tpl", templateData);
        files.add(new GeneratedFile(
                className + "CreateDto.java",
                buildFilePath("entity/dto", className + "CreateDto.java", templateData),
                createContent,
                "java"
        ));

        // UpdateDto
        String updateContent = renderTemplate("dto/updateDto.tpl", templateData);
        files.add(new GeneratedFile(
                className + "UpdateDto.java",
                buildFilePath("entity/dto", className + "UpdateDto.java", templateData),
                updateContent,
                "java"
        ));

        // QueryDto
        String queryContent = renderTemplate("dto/queryDto.tpl", templateData);
        files.add(new GeneratedFile(
                className + "QueryDto.java",
                buildFilePath("entity/dto", className + "QueryDto.java", templateData),
                queryContent,
                "java"
        ));

        return files;
    }

    /**
     * 生成控制器
     */
    private GeneratedFile generateController(Map<String, Object> templateData) {
        String controllerName = (String) templateData.get("controllerName");
        String content = renderTemplate("controller.tpl", templateData);
        String fileName = controllerName + ".java";
        String filePath = buildFilePath("controller", fileName, templateData);

        return new GeneratedFile(fileName, filePath, content, "java");
    }

    /**
     * 生成服务层
     */
    private List<GeneratedFile> generateService(Map<String, Object> templateData) {
        List<GeneratedFile> files = new ArrayList<>();
        String serviceName = (String) templateData.get("serviceName");
        String serviceImplName = (String) templateData.get("serviceImplName");
        String className = (String) templateData.get("className");
        Boolean isTreeType = (Boolean) templateData.get("isTreeType");

        // Service接口
        String serviceContent = renderTemplate("service.tpl", templateData);
        files.add(new GeneratedFile(
                serviceName + ".java",
                buildFilePath("service", serviceName + ".java", templateData),
                serviceContent,
                "java"
        ));

        // ServiceImpl实现
        String serviceImplContent = renderTemplate("serviceImpl.tpl", templateData);
        files.add(new GeneratedFile(
                serviceImplName + ".java",
                buildFilePath("service/impl", serviceImplName + ".java", templateData),
                serviceImplContent,
                "java"
        ));

        // 如果是树形结构，生成TreeVO
        if (Boolean.TRUE.equals(isTreeType)) {
            String treeVOContent = renderTemplate("vo/treeVO.tpl", templateData);
            String treeVOName = className + "TreeVO";
            files.add(new GeneratedFile(
                    treeVOName + ".java",
                    buildFilePath("entity/vo", treeVOName + ".java", templateData),
                    treeVOContent,
                    "java"
            ));
        }

        return files;
    }

    /**
     * 生成Mapper
     */
    private GeneratedFile generateMapper(Map<String, Object> templateData) {
        String mapperName = (String) templateData.get("mapperName");
        String content = renderTemplate("mapper.tpl", templateData);
        String fileName = mapperName + ".java";
        String filePath = buildFilePath("dao", fileName, templateData);

        return new GeneratedFile(fileName, filePath, content, "java");
    }

    /**
     * 生成前端代码 - 使用核心模板，根据是否树形结构生成不同组件
     */
    private List<GeneratedFile> generateFrontendCode(Map<String, Object> templateData) {
        List<GeneratedFile> files = new ArrayList<>();

        String entityName = StrUtil.lowerFirst((String) templateData.get("className"));
        String componentName = (String) templateData.get("className");
        Boolean isTreeStructure = (Boolean) templateData.get("isTreeStructure");

        // 1. 类型定义文件
        String typesContent = renderFrontendTemplate("types.tpl", templateData);
        files.add(new GeneratedFile(
                entityName + ".types.ts",
                buildFrontendFilePath(entityName + ".types.ts", templateData),
                typesContent,
                "typescript"
        ));

        // 2. API服务文件
        String apiContent = renderFrontendTemplate("api.tpl", templateData);
        files.add(new GeneratedFile(
                entityName + ".api.ts",
                buildFrontendFilePath(entityName + ".api.ts", templateData),
                apiContent,
                "typescript"
        ));

        // 3. Hooks文件
        String hooksContent = renderFrontendTemplate("hooks.tpl", templateData);
        files.add(new GeneratedFile(
                entityName + ".hooks.ts",
                buildFrontendFilePath(entityName + ".hooks.ts", templateData),
                hooksContent,
                "typescript"
        ));

        // 4. 表单组件
        String formContent = renderFrontendTemplate("form.tpl", templateData);
        files.add(new GeneratedFile(
                componentName + "Form.tsx",
                buildFrontendFilePath(componentName + "Form.tsx", templateData),
                formContent,
                "typescript"
        ));

        // 5. ListPanel组件
        String listPanelContent = renderFrontendTemplate("listPanel.tpl", templateData);
        files.add(new GeneratedFile(
                componentName + "ListPanel.tsx",
                buildFrontendFilePath(componentName + "ListPanel.tsx", templateData),
                listPanelContent,
                "typescript"
        ));

        // 6. TreePanel组件（仅在树形结构时生成）
        if (isTreeStructure != null && isTreeStructure) {
            String treePanelContent = renderFrontendTemplate("treePanel.tpl", templateData);
            files.add(new GeneratedFile(
                    componentName + "TreePanel.tsx",
                    buildFrontendFilePath(componentName + "TreePanel.tsx", templateData),
                    treePanelContent,
                    "typescript"
            ));
        }

        // 7. 页面组件 - 使用page.tpl
        String pageContent = renderFrontendTemplate("page.tpl", templateData);
        files.add(new GeneratedFile(
                componentName + "Page.tsx",
                buildFrontendFilePath(componentName + "Page.tsx", templateData),
                pageContent,
                "typescript"
        ));

        // 8. 模块导出索引文件
        String indexContent = renderFrontendTemplate("index.tpl", templateData);
        files.add(new GeneratedFile(
                "index.ts",
                buildFrontendFilePath("index.ts", templateData),
                indexContent,
                "typescript"
        ));

        // 9. Next.js路由页面文件
        String routePageContent = renderFrontendTemplate("route-page.tpl", templateData);
        files.add(new GeneratedFile(
                "page.tsx",
                buildRouteFilePath(templateData),
                routePageContent,
                "typescript"
        ));

        return files;
    }

    /**
     * 渲染模板
     */
    private String renderTemplate(String templatePath,
                                  Map<String, Object> data) {
        try {
            String fullPath = "classpath:templates/frontend-generator/backend/" + templatePath;
            log.debug("尝试渲染模板: {}", fullPath);

            // 使用Spring ResourceLoader直接读取模板内容
            org.springframework.core.io.Resource resource = resourceLoader.getResource(fullPath);
            if (!resource.exists()) {
                log.error("模板文件不存在: {}", fullPath);
                throw new RuntimeException("模板文件不存在: " + fullPath);
            }

            log.debug("模板文件存在，开始读取内容");
            String templateContent;
            try (InputStream inputStream = resource.getInputStream()) {
                templateContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }

            log.debug("模板内容读取成功，长度: {}", templateContent.length());

            // 使用Enjoy引擎渲染模板内容
            Engine engine = initEnjoyEngine();
            log.debug("Enjoy引擎初始化完成");

            Template template = engine.getTemplateByString(templateContent);
            log.debug("模板对象创建成功");

            String result = template.renderToString(data);
            log.debug("模板渲染成功，结果长度: {}", result.length());

            return result;

        } catch (Exception e) {
            log.error("渲染模板失败: {}, 错误: {}", templatePath, e.getMessage(), e);
            throw new RuntimeException("渲染模板失败: " + templatePath, e);
        }
    }

    /**
     * 渲染前端模板
     */
    private String renderFrontendTemplate(String templatePath,
                                          Map<String, Object> data) {
        try {
            String fullPath = "classpath:templates/frontend-generator/frontend/" + templatePath;
            log.debug("尝试渲染前端模板: {}", fullPath);

            // 使用Spring ResourceLoader直接读取模板内容
            org.springframework.core.io.Resource resource = resourceLoader.getResource(fullPath);
            if (!resource.exists()) {
                throw new RuntimeException("前端模板文件不存在: " + fullPath);
            }

            String templateContent;
            try (InputStream inputStream = resource.getInputStream()) {
                templateContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }

            // 使用Enjoy引擎渲染模板内容
            Engine engine = initEnjoyEngine();
            Template template = engine.getTemplateByString(templateContent);
            return template.renderToString(data);

        } catch (Exception e) {
            log.error("渲染前端模板失败: {}, 错误: {}", templatePath, e.getMessage(), e);
            throw new RuntimeException("渲染前端模板失败: " + templatePath, e);
        }
    }

    /**
     * 构建文件路径
     */
    private String buildFilePath(String subPath,
                                 String fileName,
                                 Map<String, Object> templateData) {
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
    private String buildFrontendFilePath(String fileName,
                                         Map<String, Object> templateData) {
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
    private String buildRouteFilePath(Map<String, Object> templateData) {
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

    /**
     * 判断是否为审计字段
     */
    private boolean isAuditField(String columnName) {
        return Arrays.asList("created", "created_by", "updated", "updated_by", "version").contains(columnName);
    }

    /**
     * 根据数据库字段名查找对应的Java字段名
     * 
     * @param columnConfigs 列配置列表
     * @param dbFieldName 数据库字段名（可能是完整字段名如menu_name，也可能是简化名如name）
     * @return Java字段名（驼峰命名）
     */
    private String findJavaFieldName(List<DevColumnConfig> columnConfigs, String dbFieldName) {
        if (dbFieldName == null || dbFieldName.trim().isEmpty()) {
            return null;
        }
        
        // 先尝试精确匹配数据库字段名
        for (DevColumnConfig config : columnConfigs) {
            if (dbFieldName.equalsIgnoreCase(config.getColumnName())) {
                return config.getJavaFieldName();
            }
        }
        
        // 如果没有精确匹配，尝试模糊匹配（字段名包含指定名称）
        // 例如：配置的是"name"，实际字段是"menu_name"
        for (DevColumnConfig config : columnConfigs) {
            String columnName = config.getColumnName().toLowerCase();
            String searchName = dbFieldName.toLowerCase();
            
            // 检查是否以指定名称结尾（如menu_name以name结尾）
            if (columnName.endsWith("_" + searchName) || columnName.equals(searchName)) {
                return config.getJavaFieldName();
            }
        }
        
        // 如果还是找不到，直接转换为驼峰命名
        return StrUtil.toCamelCase(dbFieldName);
    }

    /**
     * 将生成的文件写入磁盘
     *
     * @param files 生成的文件列表
     * @param overwrite 是否覆盖已存在的文件
     */
    private void writeFilesToDisk(List<GeneratedFile> files, boolean overwrite) {
        for (GeneratedFile file : files) {
            try {
                Path filePath = Paths.get(file.getFilePath());
                
                // 创建目录（如果不存在）
                Path parentDir = filePath.getParent();
                if (parentDir != null && !Files.exists(parentDir)) {
                    Files.createDirectories(parentDir);
                    log.info("创建目录: {}", parentDir);
                }
                
                // 检查文件是否已存在
                if (Files.exists(filePath) && !overwrite) {
                    log.warn("文件已存在，跳过: {}", filePath);
                    continue;
                }
                
                // 写入文件内容
                Files.writeString(filePath, file.getContent(), StandardCharsets.UTF_8, 
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                
                log.info("文件写入成功: {}", filePath);
                
            } catch (IOException e) {
                log.error("写入文件失败: {}, 错误: {}", file.getFilePath(), e.getMessage(), e);
                throw new RuntimeException("写入文件失败: " + file.getFilePath(), e);
            }
        }
    }
}