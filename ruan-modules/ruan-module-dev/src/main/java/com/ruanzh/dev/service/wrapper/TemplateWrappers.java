package com.ruanzh.dev.service.wrapper;

import cn.hutool.core.util.StrUtil;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 模板包装器类集合
 * 为模板渲染提供各种包装器对象
 *
 * @author ruanzh
 * @since 1.0
 */
public class TemplateWrappers {

    /**
     * 实体配置包装器
     */
    public static class EntityConfigWrapper {
        public boolean isWithLombok() { return true; }
        public boolean isWithSwagger() { return true; }
        public SwaggerVersionWrapper getSwaggerVersion() { return new SwaggerVersionWrapper(); }
        public boolean isWithActiveRecord() { return false; }
        public int getJdkVersion() { return 25; }
        public boolean isLombokAllArgsConstructorEnable() { return true; }
        public boolean isLombokNoArgsConstructorEnable() { return true; }
        public String getSuperClass(Object table) { return "BaseEntity"; }
    }

    /**
     * Swagger版本包装器
     */
    public static class SwaggerVersionWrapper {
        public String getName() { return "DOC"; }
    }

    /**
     * Javadoc配置包装器
     */
    public static class JavadocConfigWrapper {
        private final String author;
        
        public JavadocConfigWrapper(String author) { 
            this.author = author; 
        }
        
        public String getAuthor() { return author; }
        public String getSince() { return "1.0"; }
        public String formatColumnComment(String comment) { return comment; }
    }

    /**
     * 包配置包装器
     */
    public static class PackageConfigWrapper {
        private final String basePackage;
        
        public PackageConfigWrapper(CodeGeneratorConfig globalConfig, DevTableConfig tableConfig) {
            this.basePackage = tableConfig.getPackageName() != null && !tableConfig.getPackageName().trim().isEmpty()
                    ? tableConfig.getPackageName()
                    : globalConfig.packageName();
        }
        
        public String getServicePackage() { return basePackage + ".service"; }
        public String getEntityPackage() { return basePackage + ".entity"; }
        public String getServiceImplPackage() { return basePackage + ".service.impl"; }
        public String getMapperPackage() { return basePackage + ".dao"; }
        public String getControllerPackage() { return basePackage + ".controller"; }
    }

    /**
     * 控制器配置包装器
     */
    public static class ControllerConfigWrapper {
        public String getSuperClass() { return "BaseController"; }
        public String buildSuperClassImport() { return "com.ruanzh.base.BaseController"; }
        public String buildSuperClassName() { return "BaseController"; }
        public boolean isRestStyle() { return true; }
        public boolean getRestStyle() { return isRestStyle(); }
    }

    /**
     * 服务实现配置包装器
     */
    public static class ServiceImplConfigWrapper {
        public boolean getCacheExample() { return false; }
    }

    /**
     * Mapper配置包装器
     */
    public static class MapperConfigWrapper {
        public boolean isMapperAnnotation() { return true; }
        public String buildSuperClassImport() { return "com.mybatisflex.core.BaseMapper"; }
        public String buildSuperClassName() { return "BaseMapper"; }
    }

    /**
     * 表包装器
     */
    public static class TableWrapper {
        private final DevTableConfig tableConfig;
        private final List<DevColumnConfig> columnConfigs;

        public TableWrapper(DevTableConfig tableConfig, List<DevColumnConfig> columnConfigs) {
            this.tableConfig = tableConfig;
            this.columnConfigs = columnConfigs;
        }

        public String getComment() { return tableConfig.getTableComment(); }
        public String buildTableAnnotation() { return "@Table(\"" + tableConfig.getTableName() + "\")"; }
        public String buildExtends(boolean isBase) { return " extends BaseEntity"; }
        public String buildEntityClassName() { return tableConfig.getClassName(); }
        public String buildControllerClassName() { return tableConfig.getClassName() + "Controller"; }
        public String buildServiceClassName() { return tableConfig.getClassName() + "Service"; }
        public String buildServiceImplClassName() { return tableConfig.getClassName() + "ServiceImpl"; }
        public String buildMapperClassName() { return tableConfig.getClassName() + "Mapper"; }
        public String buildControllerRequestMappingPrefix() { return "/api"; }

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

        public ColumnWrapper getPrimaryKey() {
            DevColumnConfig pkColumn = columnConfigs.stream()
                                                    .filter(col -> col.getIsPrimaryKey() == 1)
                                                    .findFirst()
                                                    .orElse(columnConfigs.get(0));
            return new ColumnWrapper(pkColumn);
        }

        public List<ColumnWrapper> getColumns() {
            return columnConfigs.stream()
                               .map(ColumnWrapper::new)
                               .collect(Collectors.toList());
        }

        public MockGlobalConfig getGlobalConfig() { return new MockGlobalConfig(); }
    }

    /**
     * 列包装器
     */
    public static class ColumnWrapper {
        private final DevColumnConfig columnConfig;
        
        public ColumnWrapper(DevColumnConfig columnConfig) { 
            this.columnConfig = columnConfig; 
        }
        
        public String getProperty() { return columnConfig.getJavaFieldName(); }
        public String getPropertySimpleType() { return columnConfig.getJavaType(); }
        public String getComment() { return columnConfig.getColumnComment(); }
        public String getPropertyDefaultValue() { return null; }
        public String buildAnnotations() { return columnConfig.getIsPrimaryKey() == 1 ? "@Id" : ""; }
        public String getGetterMethod() { return "get" + StrUtil.upperFirst(columnConfig.getJavaFieldName()); }
        public String getSetterMethod() { return "set" + StrUtil.upperFirst(columnConfig.getJavaFieldName()); }
        public boolean isPrimaryKey() { return columnConfig.getIsPrimaryKey() == 1; }
        public String getName() { return columnConfig.getColumnName(); }
    }

    /**
     * 模拟全局配置
     */
    public static class MockGlobalConfig {
        public boolean isServiceGenerateEnable() { return true; }
    }
}