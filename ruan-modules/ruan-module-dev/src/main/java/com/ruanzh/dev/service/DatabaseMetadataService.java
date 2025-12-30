package com.ruanzh.dev.service;

import com.ruanzh.dev.entity.dto.ColumnInfo;
import com.ruanzh.dev.entity.dto.TableInfo;
import com.ruanzh.dev.entity.dto.TableStructure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 数据库元数据读取服务
 * 负责读取数据库表结构信息
 */
@Service
public class DatabaseMetadataService {
    
    private static final Logger log = LoggerFactory.getLogger(DatabaseMetadataService.class);
    
    private final DataSource dataSource;
    
    public DatabaseMetadataService(DataSource dataSource) {
        this.dataSource = dataSource;
    }
    
    /**
     * 获取所有表信息
     * @return 表信息列表
     */
    public List<TableInfo> getAllTables() {
        List<TableInfo> tables = new ArrayList<>();
        
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String catalog = connection.getCatalog();
            
            // 获取所有表
            try (ResultSet rs = metaData.getTables(catalog, null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    String tableComment = rs.getString("REMARKS");
                    String tableType = rs.getString("TABLE_TYPE");
                    String schemaName = rs.getString("TABLE_SCHEM");
                    
                    // 过滤系统表和临时表
                    if (isUserTable(tableName)) {
                        tables.add(new TableInfo(tableName, tableComment, tableType, schemaName));
                    }
                }
            }
            
            log.info("成功获取到 {} 个数据库表", tables.size());
            
        } catch (SQLException e) {
            log.error("获取数据库表信息失败", e);
            throw new RuntimeException("获取数据库表信息失败: " + e.getMessage(), e);
        }
        
        return tables;
    }
    
    /**
     * 获取表的详细结构信息
     * @param tableName 表名
     * @return 表结构信息
     */
    public TableStructure getTableStructure(String tableName) {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String catalog = connection.getCatalog();
            
            // 获取表基本信息
            TableInfo tableInfo = null;
            try (ResultSet rs = metaData.getTables(catalog, null, tableName, new String[]{"TABLE"})) {
                if (rs.next()) {
                    String tableComment = rs.getString("REMARKS");
                    String tableType = rs.getString("TABLE_TYPE");
                    String schemaName = rs.getString("TABLE_SCHEM");
                    tableInfo = new TableInfo(tableName, tableComment, tableType, schemaName);
                }
            }
            
            if (tableInfo == null) {
                throw new RuntimeException("表 " + tableName + " 不存在");
            }
            
            // 获取字段信息
            List<ColumnInfo> columns = getTableColumns(tableName);
            
            return new TableStructure(
                tableInfo.tableName(),
                tableInfo.tableComment(),
                tableInfo.tableType(),
                tableInfo.schemaName(),
                columns
            );
            
        } catch (SQLException e) {
            log.error("获取表 {} 结构信息失败", tableName, e);
            throw new RuntimeException("获取表结构信息失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 获取表的字段信息
     * @param tableName 表名
     * @return 字段信息列表
     */
    public List<ColumnInfo> getTableColumns(String tableName) {
        List<ColumnInfo> columns = new ArrayList<>();
        
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String catalog = connection.getCatalog();
            
            // 获取主键信息
            Set<String> primaryKeys = getPrimaryKeys(metaData, catalog, tableName);
            
            // 获取字段信息
            try (ResultSet rs = metaData.getColumns(catalog, null, tableName, "%")) {
                while (rs.next()) {
                    String columnName = rs.getString("COLUMN_NAME");
                    String columnType = rs.getString("TYPE_NAME");
                    Integer columnSize = rs.getInt("COLUMN_SIZE");
                    boolean nullable = rs.getInt("NULLABLE") == DatabaseMetaData.columnNullable;
                    String columnDefault = rs.getString("COLUMN_DEF");
                    String columnComment = rs.getString("REMARKS");
                    boolean isPrimaryKey = primaryKeys.contains(columnName);
                    String isAutoIncrement = rs.getString("IS_AUTOINCREMENT");
                    boolean autoIncrement = "YES".equalsIgnoreCase(isAutoIncrement);
                    Integer ordinalPosition = rs.getInt("ORDINAL_POSITION");
                    
                    columns.add(new ColumnInfo(
                        columnName,
                        columnType,
                        columnSize,
                        nullable,
                        columnDefault,
                        columnComment,
                        isPrimaryKey,
                        autoIncrement,
                        ordinalPosition
                    ));
                }
            }
            
            log.info("成功获取表 {} 的 {} 个字段信息", tableName, columns.size());
            
        } catch (SQLException e) {
            log.error("获取表 {} 字段信息失败", tableName, e);
            throw new RuntimeException("获取表字段信息失败: " + e.getMessage(), e);
        }
        
        return columns;
    }
    
    /**
     * 获取表的主键字段
     * @param metaData 数据库元数据
     * @param catalog 数据库目录
     * @param tableName 表名
     * @return 主键字段集合
     */
    private Set<String> getPrimaryKeys(DatabaseMetaData metaData, String catalog, String tableName) throws SQLException {
        Set<String> primaryKeys = new HashSet<>();
        
        try (ResultSet rs = metaData.getPrimaryKeys(catalog, null, tableName)) {
            while (rs.next()) {
                String columnName = rs.getString("COLUMN_NAME");
                primaryKeys.add(columnName);
            }
        }
        
        return primaryKeys;
    }
    
    /**
     * 获取可用的数据表（未配置的表）
     * @return 可用表列表
     */
    public List<TableStructure> getAvailableTables() {
        try {
            // 1. 获取所有表
            List<TableInfo> allTables = getAllTables();
            
            // 2. 获取已配置的表名
            Set<String> configuredTables = getConfiguredTableNames();
            
            // 3. 过滤出未配置的表
            List<TableStructure> availableTables = new ArrayList<>();
            for (TableInfo tableInfo : allTables) {
                if (!configuredTables.contains(tableInfo.tableName())) {
                    // 获取表结构
                    TableStructure structure = getTableStructure(tableInfo.tableName());
                    availableTables.add(structure);
                }
            }
            
            log.info("获取到 {} 个可用表（未配置）", availableTables.size());
            return availableTables;
            
        } catch (Exception e) {
            log.error("获取可用表列表失败", e);
            throw new RuntimeException("获取可用表列表失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 获取已配置的表名集合
     * @return 已配置的表名集合
     */
    private Set<String> getConfiguredTableNames() {
        Set<String> configuredTables = new HashSet<>();
        
        try (Connection connection = dataSource.getConnection()) {
            String sql = "SELECT table_name FROM dev_table_config";
            try (PreparedStatement stmt = connection.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    configuredTables.add(rs.getString("table_name"));
                }
            }
        } catch (SQLException e) {
            log.warn("获取已配置表名失败，将返回所有表: {}", e.getMessage());
        }
        
        return configuredTables;
    }
    
    /**
     * 判断是否为用户表（过滤系统表）
     * @param tableName 表名
     * @return 是否为用户表
     */
    private boolean isUserTable(String tableName) {
        if (tableName == null) {
            return false;
        }
        
        String lowerTableName = tableName.toLowerCase();
        
        // 过滤系统表和临时表
        return !lowerTableName.startsWith("information_schema") &&
               !lowerTableName.startsWith("performance_schema") &&
               !lowerTableName.startsWith("mysql") &&
               !lowerTableName.startsWith("sys") &&
               !lowerTableName.startsWith("tmp_") &&
               !lowerTableName.startsWith("temp_") &&
               !lowerTableName.contains("$") &&
               !lowerTableName.startsWith("_");
    }
}