package com.ruanzh.idempotent;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

/**
 * {@link Idempotent} 防重 key 的确定性生成器（纯函数，无 Spring 依赖，便于单测）。
 *
 * <p>key 形如 {@code idempotent:{accountPart}:{methodHash}:{argHash}}，固定长度、无用户可控原始文本：</p>
 * <ul>
 *     <li>{@code accountPart}：已认证账户的 UUID（{@code accountId.toString()}，36 位 hex+连字符），
 *         无账户时为 {@code anonymous}；<b>绝不</b>使用原始 loginName，避免特殊字符/注入/超长 key；</li>
 *     <li>{@code methodHash}：{@code SHA-256(类全名 + "#" + 方法名 + "(" + 参数类型全名逗号分隔 + ")")} 的
 *         小写 hex（64 位）。用参数<b>类型</b>参与签名，避免重载冲突；</li>
 *     <li>{@code argHash}：按<b>运行时类型</b>稳定序列化后 JSON 的 SHA-256 小写 hex（64 位）。
 *         参数按运行时类型序列化（同一逻辑参数类型不同、字段顺序/Map 插入顺序不同、JSON 空白不同
 *         得到同一摘要；声明类型仅用于跳过 Servlet/上传对象判定）；Servlet 对象参数
 *         （HttpServletRequest/Response、HttpSession、ServletContext、Part、MultipartFile）按类型跳过
 *         不参与摘要；不可序列化参数 <b>fail-closed</b> 抛
 *         {@link IdempotentSerializationException}，绝不降级为 identityHashCode 之类的弱摘要。</li>
 * </ul>
 *
 * <p><b>已知边界（MultipartFile/Part）</b>：MultipartFile/Part 按类型跳过、不纳入摘要（请求上下文对象，
 * 含临时文件/流状态，不可稳定序列化）；上传接口如需 {@code @Idempotent}，需另行纳入文件名 + size +
 * 内容摘要，当前不适用。</p>
 *
 * <p><b>序列化失败判定</b>：Jackson 抛异常（含循环引用 {@code StreamConstraintsException} 等）或
 * 参数（或嵌套字段）被序列化为<b>空 bean</b>（无任何可读属性，Jackson 默认静默输出 {@code {}}，属于弱摘要）
 * 即视为不可序列化，fail-closed；<b>空 Map</b>（如 {@code Map.of()}，合法确定值 {@code {}}）<b>允许</b>，
 * 不按空 bean 拒绝；<b>null 参数</b>正常参与摘要（与「无参数」区分：无参摘要为
 * {@code []}，有 null 参数为 {@code [null]}）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class IdempotentKeys {

    /** key 前缀（防重命名空间，与 apikey 的 nonce 等键隔离）。 */
    public static final String KEY_PREFIX = "idempotent:";

    /** 无登录账户时的账户段（anonymous + 参数摘要，不静默放行）。 */
    public static final String ANONYMOUS_ACCOUNT = "anonymous";

    /** SHA-256 hex 长度（64 位）。 */
    public static final int HASH_LENGTH = 64;

    /** 需跳过（不参与摘要）的 Servlet/上传对象类型：都是请求上下文对象，含连接/会话状态，不可稳定序列化。 */
    private static final Set<Class<?>> SKIPPED_TYPES = Set.of(
            ServletRequest.class,
            ServletResponse.class,
            HttpSession.class,
            ServletContext.class,
            Part.class,
            MultipartFile.class);

    private static final HexFormat HEX = HexFormat.of();

    private IdempotentKeys() {
    }

    /**
     * 生成防重 key。
     *
     * @param accountId   已认证账户 UUID（来自请求级身份快照）；null 表示无登录账户（anonymous）
     * @param methodKey   方法签名（类全名 + 方法名 + 参数类型），见 {@link #methodSignature(Class, String, Class[])}
     * @param paramTypes  参数声明类型（与 args 一一对应）
     * @param args        实参
     * @return 固定长度的防重 key
     * @throws IdempotentSerializationException 任一非跳过参数无法稳定序列化（fail-closed）
     */
    public static String build(String accountId, String methodKey, Class<?>[] paramTypes, Object[] args) {
        String accountPart = (accountId == null || accountId.isBlank()) ? ANONYMOUS_ACCOUNT : accountId;
        String methodHash = sha256Hex(methodKey);
        String argHash = sha256Hex(stableJson(paramTypes, args));
        return KEY_PREFIX + accountPart + ":" + methodHash + ":" + argHash;
    }

    /**
     * 方法签名（类全名 + 方法名 + 参数类型），用于 {@link #build} 的 methodHash 输入。
     *
     * @param declaringClass 声明类（类全名，稳定避免重载冲突）
     * @param methodName     方法名
     * @param paramTypes     参数声明类型
     * @return 方法签名串
     */
    public static String methodSignature(Class<?> declaringClass, String methodName, Class<?>[] paramTypes) {
        StringBuilder sb = new StringBuilder();
        sb.append(declaringClass == null ? "" : declaringClass.getName())
                .append('#').append(methodName == null ? "" : methodName)
                .append('(');
        if (paramTypes != null) {
            for (int i = 0; i < paramTypes.length; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(paramTypes[i] == null ? "null" : paramTypes[i].getName());
            }
        }
        return sb.append(')').toString();
    }

    /**
     * 参数稳定序列化（JSON，SHA-256 摘要的输入）。
     *
     * <p>规则：参数按<b>运行时类型</b>序列化（Jackson 对 record/字段/Map 按实际对象输出，字段名按字母序
     * 由调用方的稳定 ObjectMapper 配置保证；Map key 排序；无缩进）；{@code paramTypes} 仅用于
     * 「跳过 Servlet/上传对象」判定，不参与类型化序列化。跳过 Servlet 对象参数；null 参数保留为
     * {@code null} 占位；不可序列化（含空 bean）→ 抛 {@link IdempotentSerializationException}；
     * 空 Map 是合法确定值，允许。</p>
     *
     * @param paramTypes 参数声明类型（与 args 一一对应；仅用于跳过判定；null 表示无参）
     * @param args       实参（null 视为空数组）
     * @return 稳定 JSON 串
     */
    public static String stableJson(Class<?>[] paramTypes, Object[] args) {
        Object[] safeArgs = args == null ? new Object[0] : args;
        List<Object> canonical = new ArrayList<>(safeArgs.length);
        List<Class<?>> runtimeTypes = new ArrayList<>(safeArgs.length);
        for (int i = 0; i < safeArgs.length; i++) {
            Object arg = safeArgs[i];
            Class<?> declared = paramTypes != null && i < paramTypes.length ? paramTypes[i] : null;
            if (isSkipped(declared, arg)) {
                continue;
            }
            canonical.add(arg);
            // 运行时类型（null 参数无类型）：用于区分「空 Map（合法）→ {}」与「空 bean（fail-closed）→ {}」
            runtimeTypes.add(arg == null ? null : arg.getClass());
        }
        try {
            return IdempotentJson.writeCanonical(canonical, runtimeTypes);
        } catch (RuntimeException e) {
            throw new IdempotentSerializationException(
                    "参数无法稳定序列化（fail-closed，禁止降级为弱摘要）: " + e.getMessage(), e);
        }
    }

    /** 参数是否为需跳过的 Servlet/上传对象（声明类型或运行时类型命中）。 */
    public static boolean isSkipped(Class<?> declaredType, Object arg) {
        if (declaredType != null && isSkippedType(declaredType)) {
            return true;
        }
        return arg != null && isSkippedType(arg.getClass());
    }

    private static boolean isSkippedType(Class<?> type) {
        for (Class<?> skipped : SKIPPED_TYPES) {
            if (skipped.isAssignableFrom(type)) {
                return true;
            }
        }
        return false;
    }

    /** 规范化 JSON 的 SHA-256 hex（小写 64 位）。 */
    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HEX.formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 是 JDK 必备算法，不可用属于环境损坏，直接 fail-closed
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    /**
     * 参数稳定序列化失败异常（fail-closed：切面据此拒绝请求，不放行业务方法）。
     */
    public static class IdempotentSerializationException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public IdempotentSerializationException(String message) {
            super(message);
        }

        public IdempotentSerializationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
