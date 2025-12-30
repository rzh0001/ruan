package com.ruanzh.dev.service;

import com.ruanzh.dev.entity.DevTableConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

/**
 * BaseService增强功能测试
 * 验证新增的通用方法是否正常工作
 *
 * @author ruanzh
 * @since 1.0
 */
@SpringBootTest
@ActiveProfiles("test")
public class BaseServiceEnhancementTest {

    @Autowired
    private DevTableConfigService tableConfigService;

    /**
     * 测试链式查询操作
     */
    @Test
    public void testQueryChain() {
        // 测试查询链
        List<DevTableConfig> configs = tableConfigService.queryChain()
                .eq("configStatus", 1)
                .like("tableName", "sys_")
                .orderByDesc("created")
                .limit(10)
                .list();
        
        System.out.println("查询到 " + configs.size() + " 条记录");
        
        // 测试统计
        long count = tableConfigService.queryChain()
                .eq("configStatus", 1)
                .count();
        
        System.out.println("已完成配置数量: " + count);
        
        // 测试存在性检查
        boolean exists = tableConfigService.queryChain()
                .eq("tableName", "sys_account")
                .exists();
        
        System.out.println("sys_account配置是否存在: " + exists);
    }

    /**
     * 测试链式更新操作
     */
    @Test
    public void testUpdateChain() {
        // 测试更新链 - 批量更新配置状态
        boolean success = tableConfigService.updateChain()
                .set("configStatus", 1)
                .eq("genEntity", 1)
                .eq("genController", 1)
                .update();
        
        System.out.println("批量更新结果: " + success);
    }

    /**
     * 测试状态管理方法
     * DevTableConfig使用configStatus字段，已重写状态管理方法
     */
    @Test
    public void testStatusManagement() {
        // 创建测试配置
        DevTableConfig testConfig = new DevTableConfig();
        testConfig.setTableName("test_table");
        testConfig.setClassName("TestTable");
        testConfig.setModuleName("test");
        testConfig.setPackageName("com.ruanzh.test");
        testConfig.setFunctionName("测试表");
        testConfig.setConfigStatus(0);
        
        DevTableConfig saved = tableConfigService.save(testConfig);
        Long testId = saved.getId();
        
        try {
            // 测试启用（完成配置）
            boolean enableResult = tableConfigService.enable(testId);
            System.out.println("启用结果: " + enableResult);
            
            // 验证状态
            DevTableConfig enabled = tableConfigService.getById(testId);
            System.out.println("启用后状态: " + enabled.getConfigStatus());
            
            // 测试禁用（设为草稿）
            boolean disableResult = tableConfigService.disable(testId);
            System.out.println("禁用结果: " + disableResult);
            
            // 验证状态
            DevTableConfig disabled = tableConfigService.getById(testId);
            System.out.println("禁用后状态: " + disabled.getConfigStatus());
            
            // 测试状态切换
            boolean toggleResult = tableConfigService.toggleStatus(testId);
            System.out.println("切换状态结果: " + toggleResult);
            
            DevTableConfig toggled = tableConfigService.getById(testId);
            System.out.println("切换后状态: " + toggled.getConfigStatus());
            
        } finally {
            // 清理测试数据
            tableConfigService.removeById(testId);
        }
    }

    /**
     * 测试保存或更新方法
     */
    @Test
    public void testSaveOrUpdate() {
        // 测试新增
        DevTableConfig newConfig = new DevTableConfig();
        newConfig.setTableName("test_save_or_update");
        newConfig.setClassName("TestSaveOrUpdate");
        newConfig.setModuleName("test");
        newConfig.setPackageName("com.ruanzh.test");
        newConfig.setFunctionName("测试保存或更新");
        
        DevTableConfig result1 = tableConfigService.saveOrUpdate(newConfig);
        System.out.println("新增结果ID: " + result1.getId());
        
        // 测试更新
        result1.setFunctionName("测试保存或更新-已修改");
        DevTableConfig result2 = tableConfigService.saveOrUpdate(result1);
        System.out.println("更新结果功能名: " + result2.getFunctionName());
        
        // 清理测试数据
        tableConfigService.removeById(result1.getId());
    }

    /**
     * 测试查询增强方法
     */
    @Test
    public void testQueryEnhancements() {
        // 测试获取第一个记录
        DevTableConfig first = tableConfigService.queryChain()
                .orderBy("created")
                .one();
        
        if (first != null) {
            System.out.println("最早的配置: " + first.getTableName());
        }
        
        // 测试获取最后一个记录
        DevTableConfig last = tableConfigService.getLast(
                com.mybatisflex.core.query.QueryWrapper.create()
        );
        
        if (last != null) {
            System.out.println("最新的配置: " + last.getTableName());
        }
    }

    /**
     * 测试排序管理
     * 注意：DevTableConfig没有sortOrder字段，这里演示如何使用updateChain
     */
    @Test
    public void testSortManagement() {
        // 创建测试配置
        DevTableConfig testConfig = new DevTableConfig();
        testConfig.setTableName("test_sort");
        testConfig.setClassName("TestSort");
        testConfig.setModuleName("test");
        testConfig.setPackageName("com.ruanzh.test");
        testConfig.setFunctionName("测试排序");
        
        DevTableConfig saved = tableConfigService.save(testConfig);
        
        try {
            // 演示使用updateChain更新任意字段
            boolean updateResult = tableConfigService.updateChain()
                    .set("functionName", "测试排序-已修改")
                    .eq("id", saved.getId())
                    .update();
            System.out.println("更新字段结果: " + updateResult);
            
            // 验证更新
            DevTableConfig updated = tableConfigService.getById(saved.getId());
            System.out.println("更新后功能名: " + updated.getFunctionName());
            
        } finally {
            // 清理测试数据
            tableConfigService.removeById(saved.getId());
        }
    }
}