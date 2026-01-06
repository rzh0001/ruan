package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 生成的文件信息
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "生成的文件信息")
public class GeneratedFile {

    @Schema(description = "文件名")
    private String fileName;

    @Schema(description = "文件路径")
    private String filePath;

    @Schema(description = "文件内容")
    private String content;

    @Schema(description = "文件类型", example = "java, typescript, sql")
    private String fileType;

    @Schema(description = "文件大小（字节）")
    private Long fileSize;

    public GeneratedFile(String fileName, String filePath, String content, String fileType) {
        this.fileName = fileName;
        this.filePath = filePath;
        this.content = content;
        this.fileType = fileType;
        this.fileSize = content != null ? (long) content.getBytes().length : 0L;
    }

    /**
     * 获取相对路径（去掉项目根目录）
     */
    public String getRelativePath() {
        if (filePath == null) {
            return fileName;
        }
        
        // 查找src/main/java或src的位置
        int srcIndex = filePath.indexOf("src/main/java");
        if (srcIndex > 0) {
            return filePath.substring(srcIndex);
        }
        
        srcIndex = filePath.indexOf("src/");
        if (srcIndex > 0) {
            return filePath.substring(srcIndex);
        }
        
        return filePath;
    }

    /**
     * 判断是否为Java文件
     */
    public boolean isJavaFile() {
        return "java".equals(fileType) || (fileName != null && fileName.endsWith(".java"));
    }

    /**
     * 判断是否为TypeScript文件
     */
    public boolean isTypeScriptFile() {
        return "typescript".equals(fileType) || 
               (fileName != null && (fileName.endsWith(".ts") || fileName.endsWith(".tsx")));
    }

    /**
     * 判断是否为前端文件
     */
    public boolean isFrontendFile() {
        return isTypeScriptFile() || 
               (fileName != null && (fileName.endsWith(".js") || fileName.endsWith(".jsx") || 
                                   fileName.endsWith(".vue") || fileName.endsWith(".html") || 
                                   fileName.endsWith(".css") || fileName.endsWith(".scss")));
    }

    /**
     * 获取文件扩展名
     */
    public String getFileExtension() {
        if (fileName == null) {
            return "";
        }
        
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < fileName.length() - 1) {
            return fileName.substring(lastDotIndex + 1);
        }
        
        return "";
    }
}