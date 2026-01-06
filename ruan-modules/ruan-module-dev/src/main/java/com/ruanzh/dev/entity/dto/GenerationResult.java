package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 代码生成结果
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Schema(description = "代码生成结果")
public class GenerationResult {

    @Schema(description = "是否成功")
    private boolean success;

    @Schema(description = "结果消息")
    private String message;

    @Schema(description = "表名")
    private String tableName;

    @Schema(description = "模块名")
    private String moduleName;

    @Schema(description = "生成的文件列表")
    private List<GeneratedFile> files = new ArrayList<>();

    @Schema(description = "生成时间")
    private LocalDateTime generatedAt;

    @Schema(description = "生成耗时（毫秒）")
    private Long duration;

    @Schema(description = "错误详情")
    private String errorDetail;

    /**
     * 获取文件总数
     */
    public int getFileCount() {
        return files != null ? files.size() : 0;
    }

    /**
     * 获取Java文件数量
     */
    public long getJavaFileCount() {
        return files != null ? files.stream().filter(GeneratedFile::isJavaFile).count() : 0;
    }

    /**
     * 获取前端文件数量
     */
    public long getFrontendFileCount() {
        return files != null ? files.stream().filter(GeneratedFile::isFrontendFile).count() : 0;
    }

    /**
     * 获取总代码行数（估算）
     */
    public long getTotalLines() {
        if (files == null) {
            return 0;
        }
        
        return files.stream()
                .mapToLong(file -> {
                    if (file.getContent() != null) {
                        return file.getContent().split("\n").length;
                    }
                    return 0;
                })
                .sum();
    }

    /**
     * 获取总文件大小（字节）
     */
    public long getTotalSize() {
        if (files == null) {
            return 0;
        }
        
        return files.stream()
                .mapToLong(file -> file.getFileSize() != null ? file.getFileSize() : 0)
                .sum();
    }

    /**
     * 按文件类型分组
     */
    public Map<String, List<GeneratedFile>> getFilesByType() {
        if (files == null) {
            return Map.of();
        }
        
        return files.stream()
                .collect(Collectors.groupingBy(GeneratedFile::getFileType));
    }

    /**
     * 获取文件名列表
     */
    public List<String> getFileNames() {
        if (files == null) {
            return List.of();
        }
        
        return files.stream()
                .map(GeneratedFile::getFileName)
                .collect(Collectors.toList());
    }

    /**
     * 添加文件
     */
    public void addFile(GeneratedFile file) {
        if (files == null) {
            files = new ArrayList<>();
        }
        files.add(file);
    }

    /**
     * 添加多个文件
     */
    public void addFiles(List<GeneratedFile> fileList) {
        if (files == null) {
            files = new ArrayList<>();
        }
        files.addAll(fileList);
    }

    /**
     * 创建成功结果
     */
    public static GenerationResult success(String tableName, String moduleName, List<GeneratedFile> files) {
        GenerationResult result = new GenerationResult();
        result.setSuccess(true);
        result.setTableName(tableName);
        result.setModuleName(moduleName);
        result.setFiles(files);
        result.setGeneratedAt(LocalDateTime.now());
        result.setMessage("代码生成成功，共生成 " + files.size() + " 个文件");
        return result;
    }

    /**
     * 创建失败结果
     */
    public static GenerationResult failure(String message, String errorDetail) {
        GenerationResult result = new GenerationResult();
        result.setSuccess(false);
        result.setMessage(message);
        result.setErrorDetail(errorDetail);
        result.setGeneratedAt(LocalDateTime.now());
        return result;
    }

    /**
     * 创建失败结果
     */
    public static GenerationResult failure(String message) {
        return failure(message, null);
    }
}