package com.ruanzh.util;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 操作审计日志的请求参数脱敏工具。
 *
 * <p>递归渲染 Map / POJO / Record / 集合 / 数组，字段名（不区分大小写、忽略下划线和中划线）命中
 * password、token、code、secret 等关键词时，值一律替换为 {@link #MASK}。
 * 不做任何反射写入，只读取字段值，且对嵌套深度、集合长度和结果总长度设上限，避免恶意入参拖垮审计链路。</p>
 *
 * <p>无外部依赖，供 ruan-commons 与业务模块共用。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class SensitiveDataMasker {

    /** 统一掩码。 */
    public static final String MASK = "******";

    /** 命中即脱敏的字段名关键词（小写比较，忽略非字母数字字符）。 */
    private static final Set<String> SENSITIVE_KEYWORDS = Set.of(
            "password", "passwd", "pwd", "secret", "token", "credential",
            "code", "captcha", "verifycode", "verificationcode",
            "accesskey", "secretkey", "privatekey", "authorization", "cookie");

    /** 最大递归深度，防御循环引用或超深对象图。 */
    private static final int MAX_DEPTH = 4;

    /** 单个集合/数组最多渲染的元素个数。 */
    private static final int MAX_COLLECTION_ELEMENTS = 50;

    /** 最终字符串最大长度，防止超大参数撑爆日志字段。 */
    private static final int MAX_LENGTH = 4000;

    private SensitiveDataMasker() {
    }

    /**
     * 渲染方法参数数组。可传入与方法参数一一对应的参数名，用于顶层简单参数（如 {@code login(String, String password)}）的脱敏。
     *
     * @param args       方法实参，可为 null
     * @param paramNames 与方法参数顺序对应的参数名，允许为 null 或长度不足
     * @return 形如 {@code [arg0, arg1]} 的可读字符串，敏感值已掩码
     */
    public static String maskArgs(Object[] args, String[] paramNames) {
        if (args == null || args.length == 0) {
            return "";
        }
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < args.length; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            String name = paramNames != null && i < paramNames.length ? paramNames[i] : null;
            builder.append(isSensitiveKey(name) ? MASK : mask(args[i], 0));
        }
        builder.append(']');
        return truncate(builder.toString());
    }

    /**
     * 渲染方法参数数组（无参数名信息）。
     */
    public static String maskArgs(Object[] args) {
        return maskArgs(args, null);
    }

    /**
     * 渲染单个对象，敏感字段掩码。
     */
    public static String mask(Object value) {
        return mask(value, 0);
    }

    private static String mask(Object value, int depth) {
        if (value == null) {
            return "null";
        }
        if (depth >= MAX_DEPTH) {
            return "{...}";
        }
        if (isSimpleValue(value)) {
            return String.valueOf(value);
        }
        if (value instanceof Map<?, ?> map) {
            return maskMap(map, depth + 1);
        }
        if (value instanceof Collection<?> collection) {
            return maskCollection(collection, depth + 1);
        }
        Class<?> type = value.getClass();
        if (type.isArray()) {
            int length = Array.getLength(value);
            List<Object> items = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                items.add(Array.get(value, i));
            }
            return maskCollection(items, depth + 1);
        }
        return maskBean(value, depth + 1);
    }

    private static boolean isSimpleValue(Object value) {
        return value instanceof CharSequence
                || value instanceof Number
                || value instanceof Boolean
                || value instanceof Character
                || value instanceof Enum<?>
                || value instanceof Temporal
                || value instanceof Date
                || value instanceof UUID;
    }

    private static String maskMap(Map<?, ?> map, int depth) {
        StringBuilder builder = new StringBuilder("{");
        int index = 0;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (index >= MAX_COLLECTION_ELEMENTS) {
                builder.append(", ...");
                break;
            }
            if (index > 0) {
                builder.append(", ");
            }
            String key = String.valueOf(entry.getKey());
            builder.append(key).append('=')
                    .append(isSensitiveKey(key) ? MASK : mask(entry.getValue(), depth));
            index++;
        }
        return builder.append('}').toString();
    }

    private static String maskCollection(Collection<?> collection, int depth) {
        StringBuilder builder = new StringBuilder("[");
        int index = 0;
        for (Object item : collection) {
            if (index >= MAX_COLLECTION_ELEMENTS) {
                builder.append(", ...");
                break;
            }
            if (index > 0) {
                builder.append(", ");
            }
            builder.append(mask(item, depth));
            index++;
        }
        return builder.append(']').toString();
    }

    private static String maskBean(Object bean, int depth) {
        Map<String, String> fields = new LinkedHashMap<>();
        Class<?> type = bean.getClass();
        while (type != null && type != Object.class) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()
                        || field.getName().startsWith("this$") || fields.containsKey(field.getName())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object fieldValue = field.get(bean);
                    fields.put(field.getName(),
                            isSensitiveKey(field.getName()) ? MASK : mask(fieldValue, depth));
                } catch (Exception ignored) {
                    // 字段读取失败不应影响审计日志本身，忽略该字段即可。
                    fields.put(field.getName(), "{unreadable}");
                }
            }
            type = type.getSuperclass();
        }
        if (fields.isEmpty()) {
            return String.valueOf(bean);
        }
        StringBuilder builder = new StringBuilder("{");
        int index = 0;
        for (Map.Entry<String, String> entry : fields.entrySet()) {
            if (index >= MAX_COLLECTION_ELEMENTS) {
                builder.append(", ...");
                break;
            }
            if (index > 0) {
                builder.append(", ");
            }
            builder.append(entry.getKey()).append('=').append(entry.getValue());
            index++;
        }
        return builder.append('}').toString();
    }

    /**
     * 字段名/参数名是否属于敏感字段。忽略大小写与 {@code _ - .} 分隔符，支持键名中包含关键词（如 {@code newPassword}）。
     */
    public static boolean isSensitiveKey(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        String normalized = key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        for (String keyword : SENSITIVE_KEYWORDS) {
            if (normalized.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static String truncate(String text) {
        if (text.length() <= MAX_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_LENGTH - 3) + "...";
    }
}
