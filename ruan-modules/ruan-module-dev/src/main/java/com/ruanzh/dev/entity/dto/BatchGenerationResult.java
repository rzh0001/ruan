package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 批量代码生成结果
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Schema(description = "批量代码生成结果")
public class BatchGenerationResult {

    @Schema(description = "是否全部成功")
    private boolean allSuccess;

    @Schema(description = "总数")
    private int total;

    @Schema(description = "成功数量")
    private int successCount;

    @Schema(description = "失败数量")
    private int failureCount;

    @Schema(description = "各表的生成结果")
    private List<GenerationResult> results = new ArrayList<>();

    @Schema(description = "批量生成开始时间")
    private LocalDateTime startTime;

    @Schema(description = "批量生成结束时间")
    private LocalDateTime endTime;

    @Schema(description = "总耗时（毫秒）")
    private Long totalDuration;

    @Schema(description = "整体消息")
    private String message;

    /**
     * 添加生成结果
     */
    public void addResult(GenerationResult result) {
        if (results == null) {
            results = new ArrayList<>();
        }
        results.add(result);
        updateCounts();
    }

    /**
     * 添加多个生成结果
     */
    public void addResults(List<GenerationResult> resultList) {
        if (results == null) {
            results = new ArrayList<>();
        }
        results.addAll(resultList);
        updateCounts();
    }

    /**
     * 更新统计数据
     */
    private void updateCounts() {
        if (results == null) {
            total = 0;
            successCount = 0;
            failureCount = 0;
            allSuccess = true;
            return;
        }

        total = results.size();
        successCount = (int) results.stream().filter(GenerationResult::isSuccess).count();
        failureCount = total - successCount;
        allSuccess = failureCount == 0;
    }

    /**
     * 计算总耗时
     */
    public void calculateDuration() {
        if (startTime != null && endTime != null) {
            totalDuration = java.time.Duration.between(startTime, endTime).toMillis();
        }
    }

    /**
     * 获取成功的结果
     */
    public List<GenerationResult> getSuccessResults() {
        if (results == null) {
            return List.of();
        }
        return results.stream()
                .filter(GenerationResult::isSuccess)
                .collect(Collectors.toList());
    }

    /**
     * 获取失败的结果
     */
    public List<GenerationResult> getFailureResults() {
        if (results == null) {
            return List.of();
        }
        return results.stream()
                .filter(result -> !result.isSuccess())
                .collect(Collectors.toList());
    }

    /**
     * 获取总文件数
     */
    public int getTotalFileCount() {
        if (results == null) {
            return 0;
        }
        return results.stream()
                .mapToInt(GenerationResult::getFileCount)
                .sum();
    }

    /**
     * 获取总代码行数
     */
    public long getTotalLines() {
        if (results == null) {
            return 0;
        }
        return results.stream()
                .mapToLong(GenerationResult::getTotalLines)
                .sum();
    }

    /**
     * 按表名分组结果
     */
    public Map<String, GenerationResult> getResultsByTableName() {
        if (results == null) {
            return Map.of();
        }
        return results.stream()
                .filter(result -> result.getTableName() != null)
                .collect(Collectors.toMap(
                        GenerationResult::getTableName,
                        result -> result,
                        (existing, replacement) -> replacement
                ));
    }

    /**
     * 生成汇总消息
     */
    public void generateSummaryMessage() {
        if (allSuccess) {
            message = String.format("批量生成完成：全部 %d 个表生成成功，共生成 %d 个文件", 
                    total, getTotalFileCount());
        } else {
            message = String.format("批量生成完成：%d 个成功，%d 个失败，共生成 %d 个文件", 
                    successCount, failureCount, getTotalFileCount());
        }
    }

    /**
     * 创建成功结果
     */
    public static BatchGenerationResult success(List<GenerationResult> results) {
        BatchGenerationResult batchResult = new BatchGenerationResult();
        batchResult.setEndTime(LocalDateTime.now());
        batchResult.addResults(results);
        batchResult.generateSummaryMessage();
        return batchResult;
    }

    /**
     * 创建部分成功结果
     */
    public static BatchGenerationResult partial(List<GenerationResult> results) {
        BatchGenerationResult batchResult = new BatchGenerationResult();
        batchResult.setEndTime(LocalDateTime.now());
        batchResult.addResults(results);
        batchResult.generateSummaryMessage();
        return batchResult;
    }
}