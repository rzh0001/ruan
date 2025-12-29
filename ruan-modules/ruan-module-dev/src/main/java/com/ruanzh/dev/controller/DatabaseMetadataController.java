package com.ruanzh.dev.controller;

import com.ruanzh.dev.entity.dto.ColumnInfo;
import com.ruanzh.dev.entity.dto.TableInfo;
import com.ruanzh.dev.entity.dto.TableStructure;
import com.ruanzh.dev.service.DatabaseMetadataService;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据库元数据管理控制层
 * 提供数据库表结构信息查询功能
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestController
@Tag(name = "数据库元数据管理接口", description = "提供数据库表结构信息查询功能")
@RequestMapping("/api/database/metadata")
@RequiredArgsConstructor
public class DatabaseMetadataController {

    private final DatabaseMetadataService databaseMetadataService;

    /**
     * 获取数据库表列表
     *
     * @return 数据库表列表
     */
    @GetMapping("/tables")
    @Operation(summary = "获取数据库表列表", description = "获取当前数据库中所有用户表的基本信息")
    public Result<List<TableInfo>> getTables() {
        try {
            List<TableInfo> tables = databaseMetadataService.getAllTables();
            log.info("成功获取数据库表列表，共 {} 个表", tables.size());
            return Result.success(tables);
        } catch (Exception e) {
            log.error("获取数据库表列表失败: {}", e.getMessage(), e);
            return Result.error("获取数据库表列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取指定表的结构信息
     *
     * @param tableName 表名
     * @return 表结构信息
     */
    @GetMapping("/tables/{tableName}/structure")
    @Operation(summary = "获取表结构信息", description = "获取指定表的详细结构信息，包括字段列表")
    public Result<TableStructure> getTableStructure(
            @PathVariable @Parameter(description = "表名") String tableName) {
        try {
            TableStructure tableStructure = databaseMetadataService.getTableStructure(tableName);
            log.info("成功获取表 {} 的结构信息，包含 {} 个字段", tableName, tableStructure.columns().size());
            return Result.success(tableStructure);
        } catch (Exception e) {
            log.error("获取表 {} 结构信息失败: {}", tableName, e.getMessage(), e);
            return Result.error("获取表结构信息失败: " + e.getMessage());
        }
    }

    /**
     * 获取指定表的字段信息
     *
     * @param tableName 表名
     * @return 字段信息列表
     */
    @GetMapping("/tables/{tableName}/columns")
    @Operation(summary = "获取表字段信息", description = "获取指定表的所有字段详细信息")
    public Result<List<ColumnInfo>> getTableColumns(
            @PathVariable @Parameter(description = "表名") String tableName) {
        try {
            List<ColumnInfo> columns = databaseMetadataService.getTableColumns(tableName);
            log.info("成功获取表 {} 的字段信息，共 {} 个字段", tableName, columns.size());
            return Result.success(columns);
        } catch (Exception e) {
            log.error("获取表 {} 字段信息失败: {}", tableName, e.getMessage(), e);
            return Result.error("获取表字段信息失败: " + e.getMessage());
        }
    }

    /**
     * 检查表是否存在
     *
     * @param tableName 表名
     * @return 表是否存在
     */
    @GetMapping("/tables/{tableName}/exists")
    @Operation(summary = "检查表是否存在", description = "检查指定的表是否存在于当前数据库中")
    public Result<Boolean> checkTableExists(
            @PathVariable @Parameter(description = "表名") String tableName) {
        try {
            List<TableInfo> allTables = databaseMetadataService.getAllTables();
            boolean exists = allTables.stream()
                    .anyMatch(table -> table.tableName().equalsIgnoreCase(tableName));
            log.info("检查表 {} 是否存在: {}", tableName, exists);
            return Result.success(exists);
        } catch (Exception e) {
            log.error("检查表 {} 是否存在失败: {}", tableName, e.getMessage(), e);
            return Result.error("检查表是否存在失败: " + e.getMessage());
        }
    }
}