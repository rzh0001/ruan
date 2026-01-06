package com.ruanzh.dev.util;

import cn.hutool.core.util.StrUtil;
import com.ruanzh.dev.entity.dto.GeneratedFile;
import com.ruanzh.dev.entity.dto.GenerationResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 文件下载工具类
 * 提供代码文件的下载功能
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class FileDownloadUtils {

    /**
     * 创建单个文件下载响应
     *
     * @param file 生成的文件
     * @return 文件下载响应
     */
    public static ResponseEntity<ByteArrayResource> createSingleFileDownload(GeneratedFile file) {
        try {
            byte[] fileBytes = file.getContent().getBytes(StandardCharsets.UTF_8);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(getMediaTypeForFile(file));
            headers.setContentDispositionFormData("attachment", 
                URLEncoder.encode(file.getFileName(), StandardCharsets.UTF_8));
            headers.setContentLength(fileBytes.length);
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(new ByteArrayResource(fileBytes));
                    
        } catch (Exception e) {
            log.error("创建单个文件下载失败: {}", file.getFileName(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 创建ZIP文件下载响应
     *
     * @param result   生成结果
     * @param fileName ZIP文件名
     * @return ZIP文件下载响应
     */
    public static ResponseEntity<ByteArrayResource> createZipDownload(GenerationResult result, String fileName) {
        try {
            byte[] zipBytes = createZipFile(result.getFiles(), null);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", 
                URLEncoder.encode(fileName, StandardCharsets.UTF_8));
            headers.setContentLength(zipBytes.length);
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(new ByteArrayResource(zipBytes));
                    
        } catch (Exception e) {
            log.error("创建ZIP文件下载失败: {}", fileName, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 创建批量ZIP文件下载响应
     *
     * @param results  生成结果列表
     * @param fileName ZIP文件名
     * @return ZIP文件下载响应
     */
    public static ResponseEntity<ByteArrayResource> createBatchZipDownload(List<GenerationResult> results, String fileName) {
        try {
            byte[] zipBytes = createBatchZipFile(results);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", 
                URLEncoder.encode(fileName, StandardCharsets.UTF_8));
            headers.setContentLength(zipBytes.length);
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(new ByteArrayResource(zipBytes));
                    
        } catch (Exception e) {
            log.error("创建批量ZIP文件下载失败: {}", fileName, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 创建ZIP文件
     *
     * @param files      文件列表
     * @param folderName 文件夹名称（可选）
     * @return ZIP文件字节数组
     */
    public static byte[] createZipFile(List<GeneratedFile> files, String folderName) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (GeneratedFile file : files) {
                String entryPath = StrUtil.isNotBlank(folderName) ? 
                        folderName + "/" + file.getRelativePath() : file.getRelativePath();
                
                ZipEntry entry = new ZipEntry(entryPath);
                zos.putNextEntry(entry);
                
                byte[] fileBytes = file.getContent().getBytes(StandardCharsets.UTF_8);
                zos.write(fileBytes);
                zos.closeEntry();
            }
        }
        
        return baos.toByteArray();
    }

    /**
     * 创建批量ZIP文件
     *
     * @param results 生成结果列表
     * @return ZIP文件字节数组
     */
    public static byte[] createBatchZipFile(List<GenerationResult> results) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (GenerationResult result : results) {
                String tableFolder = StrUtil.isNotBlank(result.getTableName()) ? 
                        result.getTableName() : "unknown_table";
                
                for (GeneratedFile file : result.getFiles()) {
                    String entryPath = tableFolder + "/" + file.getRelativePath();
                    ZipEntry entry = new ZipEntry(entryPath);
                    zos.putNextEntry(entry);
                    
                    byte[] fileBytes = file.getContent().getBytes(StandardCharsets.UTF_8);
                    zos.write(fileBytes);
                    zos.closeEntry();
                }
            }
        }
        
        return baos.toByteArray();
    }

    /**
     * 根据文件类型获取MediaType
     *
     * @param file 生成的文件
     * @return MediaType
     */
    public static MediaType getMediaTypeForFile(GeneratedFile file) {
        String extension = file.getFileExtension().toLowerCase();
        
        return switch (extension) {
            case "java" -> MediaType.TEXT_PLAIN;
            case "ts", "tsx" -> MediaType.TEXT_PLAIN;
            case "js", "jsx" -> MediaType.TEXT_PLAIN;
            case "json" -> MediaType.APPLICATION_JSON;
            case "xml" -> MediaType.APPLICATION_XML;
            case "sql" -> MediaType.TEXT_PLAIN;
            case "html" -> MediaType.TEXT_HTML;
            case "css" -> MediaType.valueOf("text/css");
            case "scss" -> MediaType.valueOf("text/scss");
            case "md" -> MediaType.TEXT_PLAIN;
            case "yml", "yaml" -> MediaType.valueOf("text/yaml");
            case "properties" -> MediaType.TEXT_PLAIN;
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }

    /**
     * 构建下载文件名
     *
     * @param tableName 表名
     * @param suffix    后缀
     * @return 文件名
     */
    public static String buildDownloadFileName(String tableName, String suffix) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String safeTableName = StrUtil.isNotBlank(tableName) ? tableName : "unknown";
        return String.format("generated_code_%s_%s%s", safeTableName, timestamp, suffix);
    }

    /**
     * 构建批量下载文件名
     *
     * @param tableCount 表数量
     * @return 文件名
     */
    public static String buildBatchDownloadFileName(int tableCount) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        return String.format("batch_generated_code_%d_tables_%s.zip", tableCount, timestamp);
    }

    /**
     * 验证文件名安全性
     *
     * @param fileName 文件名
     * @return 是否安全
     */
    public static boolean isFileNameSafe(String fileName) {
        if (StrUtil.isBlank(fileName)) {
            return false;
        }
        
        // 检查是否包含危险字符
        String[] dangerousChars = {"..", "/", "\\", ":", "*", "?", "\"", "<", ">", "|"};
        for (String dangerousChar : dangerousChars) {
            if (fileName.contains(dangerousChar)) {
                return false;
            }
        }
        
        return true;
    }

    /**
     * 清理文件名
     *
     * @param fileName 原始文件名
     * @return 清理后的文件名
     */
    public static String sanitizeFileName(String fileName) {
        if (StrUtil.isBlank(fileName)) {
            return "unknown";
        }
        
        // 替换危险字符
        return fileName.replaceAll("[.:/\\\\*?\"<>|]", "_");
    }
}