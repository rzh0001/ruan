package com.ruanzh.dev.config;

/**
 * 代码生成器常量
 *
 * @author ruanzh
 * @since 1.0
 */
public class CodeGenConstants {

    /**
     * 生成开关常量
     */
    public static class GenerationSwitch {
        /** 启用 */
        public static final Integer ENABLED = 1;
        /** 禁用 */
        public static final Integer DISABLED = 0;
    }

    /**
     * 表单控件类型常量
     */
    public static class FormType {
        /** 输入框 */
        public static final String INPUT = "input";
        /** 选择框 */
        public static final String SELECT = "select";
        /** 文本域 */
        public static final String TEXTAREA = "textarea";
        /** 日期选择器 */
        public static final String DATE = "date";
        /** 日期时间选择器 */
        public static final String DATETIME = "datetime";
        /** 数字输入框 */
        public static final String NUMBER = "number";
        /** 开关 */
        public static final String SWITCH = "switch";
        /** 单选框 */
        public static final String RADIO = "radio";
        /** 复选框 */
        public static final String CHECKBOX = "checkbox";
        /** 密码输入框 */
        public static final String PASSWORD = "password";
        /** 邮箱输入框 */
        public static final String EMAIL = "email";
        /** 手机号输入框 */
        public static final String MOBILE = "mobile";
        /** URL输入框 */
        public static final String URL = "url";
    }

    /**
     * 查询类型常量
     */
    public static class QueryType {
        /** 等于 */
        public static final String EQ = "eq";
        /** 不等于 */
        public static final String NE = "ne";
        /** 模糊查询 */
        public static final String LIKE = "like";
        /** 大于 */
        public static final String GT = "gt";
        /** 大于等于 */
        public static final String GE = "ge";
        /** 小于 */
        public static final String LT = "lt";
        /** 小于等于 */
        public static final String LE = "le";
        /** 包含 */
        public static final String IN = "in";
        /** 范围查询 */
        public static final String BETWEEN = "between";
    }

    /**
     * Java类型常量
     */
    public static class JavaType {
        public static final String STRING = "String";
        public static final String INTEGER = "Integer";
        public static final String LONG = "Long";
        public static final String DOUBLE = "Double";
        public static final String FLOAT = "Float";
        public static final String BIG_DECIMAL = "BigDecimal";
        public static final String LOCAL_DATE = "LocalDate";
        public static final String LOCAL_TIME = "LocalTime";
        public static final String LOCAL_DATE_TIME = "LocalDateTime";
        public static final String BOOLEAN = "Boolean";
    }

    /**
     * 数据库类型常量
     */
    public static class DatabaseType {
        public static final String VARCHAR = "varchar";
        public static final String CHAR = "char";
        public static final String TEXT = "text";
        public static final String LONGTEXT = "longtext";
        public static final String INT = "int";
        public static final String BIGINT = "bigint";
        public static final String TINYINT = "tinyint";
        public static final String DECIMAL = "decimal";
        public static final String DOUBLE = "double";
        public static final String FLOAT = "float";
        public static final String DATE = "date";
        public static final String TIME = "time";
        public static final String DATETIME = "datetime";
        public static final String TIMESTAMP = "timestamp";
    }

    /**
     * 模板文件常量
     */
    public static class Template {
        // 后端模板
        public static final String ENTITY = "entity.tpl";
        public static final String CONTROLLER = "controller.tpl";
        public static final String SERVICE = "service.tpl";
        public static final String SERVICE_IMPL = "serviceImpl.tpl";
        public static final String MAPPER = "mapper.tpl";
        public static final String CREATE_DTO = "createDto.tpl";
        public static final String UPDATE_DTO = "updateDto.tpl";
        public static final String QUERY_DTO = "queryDto.tpl";
        public static final String VO = "vo.tpl";
        
        // 前端模板
        public static final String TYPES = "types.tpl";
        public static final String API = "api.tpl";
        public static final String FORM = "form.tpl";
        public static final String LIST_PANEL = "listPanel.tpl";
        public static final String MAIN_PAGE = "mainPage.tpl";
        public static final String HOOKS = "hooks.tpl";
        public static final String INDEX = "index.tpl";
    }

    /**
     * 默认排除字段
     */
    public static final String DEFAULT_EXCLUDE_COLUMNS = "id,created,created_by,updated,updated_by,version";

    /**
     * 审计字段
     */
    public static final String[] AUDIT_FIELDS = {
        "id", "created", "created_by", "updated", "updated_by", "version"
    };

    /**
     * 树形结构字段
     */
    public static class TreeFields {
        public static final String PARENT_ID = "parent_id";
        public static final String PARENT_ID_CAMEL = "parentId";
        public static final String LEVEL_PATH = "level_path";
        public static final String SORT_ORDER = "sort_order";
    }

    /**
     * 常见字典字段映射
     */
    public static class DictMapping {
        public static final String STATUS = "sys_status";
        public static final String GENDER = "sys_gender";
        public static final String TYPE = "sys_type";
        public static final String DATA_SCOPE = "sys_data_scope";
    }
}