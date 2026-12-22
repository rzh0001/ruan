package com.ruanzh.orm;

import com.mybatisflex.core.dialect.IDialect;
import com.mybatisflex.core.logicdelete.AbstractLogicDeleteProcessor;
import com.mybatisflex.core.table.TableInfo;
import com.ruanzh.web.exception.BusinessException;

import java.util.Set;

/**
 * 双字段逻辑删除处理器：{@code deleted}（TINYINT 0正常/1已删）+ {@code delete_time}（BIGINT 删除时间戳）。
 *
 * <p>{@code deleted} 是唯一的逻辑删除列（{@code BaseEntity.deleted}，
 * {@code @Column(isLogicDelete = true)}），正常值 0；{@code delete_time} 是普通列，
 * 不参与逻辑删除判断，只作唯一键 {@code (业务key, delete_time)} 的差分：
 * 正常行 0，删除时与 {@code deleted = 1} 一并写入当前时间戳（毫秒级）。</p>
 *
 * <p>本处理器覆盖 {@link #buildLogicDeletedSet(String, TableInfo, IDialect)}，让 MyBatis-Flex
 * 生成的删除 SQL 同时写两列：{@code SET `deleted` = 1, `delete_time` = ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000)}。
 * 该 SET 拼接路径（{@code CommonsDialectImpl.forDeleteEntityById} 等）把返回的字符串<b>原样</b>
 * 拼接且<b>无参数绑定</b>，所以这里必须内联 SQL 函数（不能使用 {@code ?} 占位符）。
 * 时间精度取毫秒：秒级 {@code UNIX_TIMESTAMP()} 下「同 key 同秒删两次」会撞唯一键
 * {@code (key, delete_time)}；毫秒级极大降低碰撞概率，且与数据库时区一致。</p>
 *
 * <p><b>本处理器完全自洽：不读 {@code FlexGlobalConfig} 的任何全局配置</b>（正常值 0、删除值 1、
 * 时间戳表达式均为本类常量/方法实现，{@code FlexGlobalConfig.setNormalValueOfLogicDelete /
 * setDeletedValueOfLogicDelete} 都不会影响本处理器）。{@link #buildLogicDeletedSet} 的 SET 片段用
 * {@code getLogicDeletedValue()} 拼接（不硬编码 {@code = 1}、也不额外处理引号），
 * <b>只有子类 override {@code getLogicDeletedValue()} 才会改变 SET 里的删除值</b>；
 * 全局配置（FlexGlobalConfig）对它无效。</p>
 *
 * <p><b>日志表保护</b>：{@code sys_login_log}、{@code sys_operation_log}、{@code job_log}、
 * {@code sys_password_history} 虽然继承 {@code BaseEntity} 带 {@code deleted} 列，但日志「只增不改不删」，
 * 不允许逻辑删除；删除时在本处理器直接拒绝（{@link BusinessException}），避免误伤审计日志。</p>
 *
 * <p>注册方式：由 {@code MyBatisFlexConfiguration} 声明 {@code @Bean LogicDeleteProcessor}，
 * MyBatis-Flex Spring Boot starter 的 {@code MybatisFlexAutoConfiguration} 通过
 * {@code ObjectProvider} 取到并调用 {@code LogicDeleteManager.setProcessor(bean)}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class DeleteTimeLogicDeleteProcessor extends AbstractLogicDeleteProcessor {

    /** 删除时间戳列名：普通列，仅参与唯一键差分。 */
    public static final String DELETE_TIME_COLUMN = "delete_time";

    /** 删除时写入 delete_time 的毫秒级时间戳 SQL 表达式（DB 侧时间，避免同 key 同秒撞唯一键）。 */
    public static final String DELETE_TIME_EXPRESSION = "ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000)";

    /** 只增不改不删的日志表：禁止逻辑删除（处理后仍保留 deleted/delete_time 列，但恒为 0）。 */
    public static final Set<String> PROTECTED_LOG_TABLES = Set.of(
            "sys_login_log", "sys_operation_log", "job_log", "sys_password_history");

    /**
     * 删除 SQL 的 SET 片段：{@code `deleted` = <删除值>, `delete_time` = 毫秒时间戳表达式}。
     *
     * <p>无参数收集器，必须内联；{@code logicColumn} 即逻辑删除列（deleted）。
     * 日志表（{@link #PROTECTED_LOG_TABLES}）禁止删除，直接抛 {@link BusinessException}。</p>
     */
    @Override
    public String buildLogicDeletedSet(String logicColumn, TableInfo tableInfo, IDialect dialect) {
        rejectProtectedLogTable(tableInfo);
        return dialect.wrap(logicColumn) + " = " + getLogicDeletedValue() + ", "
                + dialect.wrap(DELETE_TIME_COLUMN) + " = " + DELETE_TIME_EXPRESSION;
    }

    /** 日志表（只增不改不删）禁止逻辑删除：任何 deleteById/deleteByQuery 路径都会经过本方法。 */
    private void rejectProtectedLogTable(TableInfo tableInfo) {
        if (tableInfo == null) {
            return;
        }
        String tableName = tableInfo.getTableName();
        if (tableName != null && PROTECTED_LOG_TABLES.contains(tableName.toLowerCase())) {
            throw new BusinessException("日志表不允许删除: " + tableName);
        }
    }

    /** 正常值：0（deleted=0；QueryWrapper 条件走参数绑定，单条/插入走字面量）。 */
    @Override
    public Object getLogicNormalValue() {
        return 0;
    }

    /** 删除值：1（由 {@link #buildLogicDeletedSet} 拼接，与 {@code getLogicDeletedValue()} 保持联动）。 */
    @Override
    public Object getLogicDeletedValue() {
        return 1;
    }
}
