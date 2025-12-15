package com.ruanzh.database;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 数据库初始化检查器
 * 检查权限系统相关表是否已创建
 */
@Slf4j
@Component
public class DatabaseInitializer implements CommandLineRunner {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        checkPermissionSystemTables();
    }

    /**
     * 检查权限系统表是否存在
     */
    private void checkPermissionSystemTables() {
        try {
            log.info("开始检查权限系统数据库表...");
            
            // 检查核心权限表
            String[] requiredTables = {
                "sys_dept", "sys_position", "sys_role", 
                "sys_account_role", "sys_menu", "sys_permission",
                "sys_role_menu", "sys_role_permission", "sys_data_permission"
            };
            
            boolean allTablesExist = true;
            for (String tableName : requiredTables) {
                if (!tableExists(tableName)) {
                    log.warn("权限系统表 {} 不存在", tableName);
                    allTablesExist = false;
                }
            }
            
            // 检查 sys_account 表是否已扩展权限字段
            if (!columnExists("sys_account", "dept_id")) {
                log.warn("sys_account 表缺少权限相关字段 (dept_id, position_id, real_name, is_dept_leader)");
                allTablesExist = false;
            }
            
            if (allTablesExist) {
                log.info("✅ 权限系统数据库表检查通过，所有必需的表都已存在");
            } else {
                log.error("❌ 权限系统数据库表不完整，请执行 V5__create_permission_system.sql 迁移脚本");
                log.error("📖 详细说明请参考: docs/database/README.md");
            }
            
        } catch (Exception e) {
            log.error("检查权限系统数据库表时发生错误: {}", e.getMessage());
        }
    }
    
    /**
     * 检查表是否存在
     */
    private boolean tableExists(String tableName) {
        try {
            String sql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?";
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, tableName);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * 检查列是否存在
     */
    private boolean columnExists(String tableName, String columnName) {
        try {
            String sql = "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?";
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, tableName, columnName);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }
}