package com.ruanzh.orm;

/**
 * 表模式（范围条件规则匹配用）：只支持 <b>exact</b> 与 <b>prefix</b>，不做 glob、不开放正则。
 *
 * <p>写法：{@code exact:表名} 或 {@code prefix:前缀*}（如 {@code user_*}）；也接受不带前缀的
 * {@code 表名} 视为 exact。统一 trim + 小写；匹配对象是去 schema/反引号后的 base table name。</p>
 *
 * <p>拒绝：全表通配 {@code *}（无意义的前缀空模式）、{}、双星 {@code **}（不做静默归一，直接报错，
 * 要求统一写 {@code user_*}）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class ScopeTablePattern {

    /** 匹配类型。 */
    public enum Kind {
        /** 精确表名（优先级最高）。 */
        EXACT,
        /** 前缀匹配（{@code prefix*}，优先级低于 exact；**prefix 不允许相互重叠**，重叠在 freeze 时 fail-fast）。 */
        PREFIX
    }

    private final Kind kind;
    private final String text;
    private final String raw;

    private ScopeTablePattern(Kind kind, String text, String raw) {
        this.kind = kind;
        this.text = text;
        this.raw = raw;
    }

    /**
     * 解析表模式。
     *
     * @param spec 模式串：{@code exact:foo}、{@code prefix:foo*}、{@code foo}（= exact）
     * @return 解析后的模式
     * @throws IllegalArgumentException 非法模式（空、{@code *} 全表通配、{@code **}、非法字符）
     */
    public static ScopeTablePattern parse(String spec) {
        if (spec == null || spec.trim().isEmpty()) {
            throw new IllegalArgumentException("表模式不能为空");
        }
        String trimmed = spec.trim();
        Kind kind;
        String body;
        int colon = trimmed.indexOf(':');
        if (colon >= 0) {
            String head = trimmed.substring(0, colon).trim().toLowerCase(java.util.Locale.ROOT);
            body = trimmed.substring(colon + 1).trim();
            if ("exact".equals(head)) {
                kind = Kind.EXACT;
            } else if ("prefix".equals(head)) {
                kind = Kind.PREFIX;
            } else {
                throw new IllegalArgumentException("不支持的模式类型（只支持 exact / prefix）: " + spec);
            }
        } else {
            kind = Kind.EXACT;
            body = trimmed;
        }
        if (body.isEmpty()) {
            throw new IllegalArgumentException("表模式不能为空: " + spec);
        }
        if (body.contains("**")) {
            throw new IllegalArgumentException("不支持 ** 通配，请统一写单个前缀 *（如 user_*）: " + spec);
        }
        // 与 matches 侧统一：先去 schema/反引号（`db`.`sys_api_key` / db.sys_api_key → sys_api_key）再校验。
        // 避免注册时不报错、matches 却永远 false 的「静默死规则」。
        String withoutQuotes = body.replace("`", "").trim();
        int dot = withoutQuotes.lastIndexOf('.');
        String base = dot >= 0 ? withoutQuotes.substring(dot + 1).trim() : withoutQuotes;
        if (base.isEmpty()) {
            throw new IllegalArgumentException("表模式不能为空: " + spec);
        }
        String normalized = base.toLowerCase(java.util.Locale.ROOT);
        if (kind == Kind.EXACT) {
            if (normalized.contains("*")) {
                throw new IllegalArgumentException("exact 模式不能含 *（前缀请用 prefix:）： " + spec);
            }
            if (!IDENTIFIER.matcher(normalized).matches()) {
                throw new IllegalArgumentException("exact 模式含非法字符（只允许 [A-Za-z0-9_]）: " + spec);
            }
            return new ScopeTablePattern(Kind.EXACT, normalized, spec);
        }
        // PREFIX
        if (!normalized.endsWith("*") || normalized.indexOf('*') != normalized.length() - 1) {
            throw new IllegalArgumentException("prefix 模式必须以单个 * 结尾（如 user_*）: " + spec);
        }
        String prefix = normalized.substring(0, normalized.length() - 1);
        if (prefix.isEmpty()) {
            throw new IllegalArgumentException("拒绝全表通配 *（会接管所有表）: " + spec);
        }
        if (!IDENTIFIER.matcher(prefix).matches()) {
            throw new IllegalArgumentException("prefix 模式含非法字符（只允许 [A-Za-z0-9_]）: " + spec);
        }
        return new ScopeTablePattern(Kind.PREFIX, prefix, spec);
    }

    /** 合法标识符字符集（[A-Za-z0-9_]，小写归一后校验）。 */
    private static final java.util.regex.Pattern IDENTIFIER = java.util.regex.Pattern.compile("[a-z0-9_]+");

    /** 匹配类型。 */
    public Kind kind() {
        return kind;
    }

    /** 归一化后的匹配文本（小写；exact=表名，prefix=前缀不含 *）。 */
    public String text() {
        return text;
    }

    /** 原始模式串（日志/错误信息用）。 */
    public String raw() {
        return raw;
    }

    /** 去 schema/反引号后的 base table name 是否匹配本模式（入参需已小写）。 */
    public boolean matches(String baseTableName) {
        if (baseTableName == null || baseTableName.isEmpty()) {
            return false;
        }
        String name = stripSchemaAndQuotes(baseTableName).toLowerCase(java.util.Locale.ROOT);
        if (kind == Kind.EXACT) {
            return text.equals(name);
        }
        return name.startsWith(text);
    }

    /**
     * 匹配优先级（数值越大优先级越高）：exact 最高；prefix 内部**不支持重叠**（互为前缀的 prefix 在
     * {@code freezeScopeConditionRules()} 启动 fail-fast），此处的 prefix 长度仅用于理论排序，不构成
     * 「最长前缀胜出」的语义承诺。
     */
    public int priority() {
        return kind == Kind.EXACT ? Integer.MAX_VALUE : text.length();
    }

    /** 去掉 schema 前缀与反引号（{@code `db`.`table`} → {@code table}）。 */
    public static String stripSchemaAndQuotes(String tableName) {
        String s = tableName.trim();
        int dot = s.lastIndexOf('.');
        if (dot >= 0) {
            s = s.substring(dot + 1);
        }
        return s.replace("`", "").trim();
    }

    @Override
    public String toString() {
        return raw;
    }
}
