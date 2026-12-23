package com.ruanzh.orm;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 数据权限条件在「单条主键路径」使用的安全 SQL 字面量 helper。
 *
 * <p>MyBatis-Flex 的单条主键钩子 {@code prepareAuth(String, String, StringBuilder, OperateType)} /
 * {@code prepareAuth(TableInfo, StringBuilder, OperateType)} 没有 SQL 参数收集器，provider 返回的条件
 * 只能渲染成内联字面量 SQL（{@code RawQueryCondition}）。手拼字面量容易遗漏转义，统一用本类：</p>
 * <ul>
 *     <li>{@link #uuidBinary(UUID)}：BINARY(16) 安全 UUID 字面量
 *         {@code UNHEX(REPLACE('uuid','-',''))}（与方言 {@code uuidBinaryLiteral} 一致）；</li>
 *     <li>{@link #string(String)}：字符串字面量（单引号包裹，内部单引号/反斜杠按 MySQL 规则转义）；</li>
 *     <li>{@link #dateTime(LocalDateTime)} / {@link #date(LocalDate)}：时间字面量。</li>
 * </ul>
 * <p>非 null 入参之外的防御：number 类的辅助 {@link #number(Number)} 只接受有限数值并原样输出
 * （拒绝 NaN/Infinity）；identifier 校验见 {@link #safeIdentifier(String)}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class ScopeSqlLiterals {

    private ScopeSqlLiterals() {
    }

    /**
     * 单引号字符串字面量（MySQL 默认 SQL 模式下的转义：反斜杠、单引号、控制字符）。
     *
     * <p><b>假设</b>：连接处于 MySQL 默认（非 {@code NO_BACKSLASH_ESCAPES}）模式，反斜杠是转义字符。
     * 转义集合：{@code \\}、{@code ''}、{@code \0}、{@code \n}、{@code \r}、{@code \b}（退格）、
     * {@code \t}（制表）、{@code \x1a}（Ctrl-Z，Windows 行尾 EOF 字符）；其余控制字符按原样输出
     * （只可能出现在字面量内部，不会破坏引号边界）。若未来启用 NO_BACKSLASH_ESCAPES，需要改用
     * {@code ''} 转义所有单引号并单独处理反斜杠。</p>
     */
    public static String string(String value) {
        if (value == null) {
            throw new IllegalArgumentException("string 字面量不能为 null");
        }
        StringBuilder sb = new StringBuilder(value.length() + 8).append('\'');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '\'' -> sb.append("''");
                case '\0' -> sb.append("\\0");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\b' -> sb.append("\\b");
                case '\t' -> sb.append("\\t");
                case 0x1a -> sb.append("\\Z");
                default -> sb.append(c);
            }
        }
        return sb.append('\'').toString();
    }

    /**
     * BINARY(16) 安全 UUID 字面量：{@code UNHEX(REPLACE('uuid','-',''))}。
     *
     * <p>全库 UUID 列是 BINARY(16)，36 字符 ASCII 字面量与列恒不相等；{@code UUID.toString()} 仅含
     * hex 与 hyphen，无注入风险。</p>
     */
    public static String uuidBinary(UUID uuid) {
        if (uuid == null) {
            throw new IllegalArgumentException("uuid 字面量不能为 null");
        }
        return "UNHEX(REPLACE('" + uuid + "','-',''))";
    }

    /** 时间字面量：{@code 'yyyy-MM-dd HH:mm:ss'}（毫秒截断，MySQL DATETIME 兼容）。 */
    public static String dateTime(LocalDateTime value) {
        if (value == null) {
            throw new IllegalArgumentException("dateTime 字面量不能为 null");
        }
        return "'" + value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "'";
    }

    /** 日期字面量：{@code 'yyyy-MM-dd'}。 */
    public static String date(LocalDate value) {
        if (value == null) {
            throw new IllegalArgumentException("date 字面量不能为 null");
        }
        return "'" + value.format(DateTimeFormatter.ISO_LOCAL_DATE) + "'";
    }

    /** 数值字面量：仅有限数值（拒绝 NaN/Infinity，避免拼出非法 SQL）。 */
    public static String number(Number value) {
        if (value == null) {
            throw new IllegalArgumentException("number 字面量不能为 null");
        }
        if (value instanceof Double d && (d.isNaN() || d.isInfinite())) {
            throw new IllegalArgumentException("number 字面量不能为 NaN/Infinity");
        }
        if (value instanceof Float f && (f.isNaN() || f.isInfinite())) {
            throw new IllegalArgumentException("number 字面量不能为 NaN/Infinity");
        }
        return value.toString();
    }

    /**
     * 安全标识符（表名/列名/别名）：仅允许 {@code [A-Za-z0-9_]+}；非法返回 null（调用方 fail-closed）。
     */
    public static String safeIdentifier(String identifier) {
        if (identifier == null) {
            return null;
        }
        String trimmed = identifier.trim();
        return trimmed.matches("[A-Za-z0-9_]+") ? trimmed : null;
    }
}
