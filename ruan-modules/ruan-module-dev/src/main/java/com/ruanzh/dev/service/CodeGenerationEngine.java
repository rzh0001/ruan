package com.ruanzh.dev.service;
import java.util.UUID;

import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.entity.dto.GeneratedFile;
import com.ruanzh.dev.entity.dto.GenerationOptions;
import com.ruanzh.dev.entity.dto.GenerationResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 代码生成引擎核心服务
 * 负责协调各个组件完成代码生成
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
    private final TemplateDataService templateDataService;
    private final CodeGeneratorService codeGeneratorService;

    /**
     * 生成代码
     *
     * @param configId 表配置ID
     * @param options  生成选项
     * @return 生成结果
     */
    public GenerationResult generateCode(UUID configId, GenerationOptions options) {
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
    public Map<String, String> previewCode(UUID configId, GenerationOptions options) {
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
    public List<GeneratedFile> previewCodeWithPath(UUID configId, GenerationOptions options) {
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
    private GenerationResult generateCodeInternal(UUID configId, GenerationOptions options) {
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
            Map<String, Object> templateData = templateDataService.buildTemplateData(tableConfig, columnConfigs, globalConfig);

            // 3. 生成各类文件
            GenerationResult result = new GenerationResult();
            result.setTableName(tableConfig.getTableName());
            result.setModuleName(tableConfig.getModuleName());
            result.setGeneratedAt(LocalDateTime.now());

            List<GeneratedFile> files = new ArrayList<>();

            // 生成后端代码（检查后端总开关）
            if (options.shouldGenerateBackend()) {
                if (options.isGenEntity()) {
                    files.add(codeGeneratorService.generateEntity(templateData));
                }

                if (options.isGenDto()) {
                    files.addAll(codeGeneratorService.generateDTOs(templateData));
                }

                if (options.isGenController()) {
                    files.add(codeGeneratorService.generateController(templateData));
                }

                if (options.isGenService()) {
                    files.addAll(codeGeneratorService.generateService(templateData));
                }

                if (options.isGenMapper()) {
                    files.add(codeGeneratorService.generateMapper(templateData));
                }
            }

            // 生成前端代码（检查前端总开关和各个分项）
            if (options.shouldGenerateFrontend()) {
                files.addAll(codeGeneratorService.generateFrontendCode(templateData, options));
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