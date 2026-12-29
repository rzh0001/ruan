package com.ruanzh.auth.apikey;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 自研可重复读请求包装：拦截器验签读完 body 后，Controller 仍能读到完整 body。
 *
 * <p><b>为什么不用 {@code ContentCachingRequestWrapper}</b>：它只在被读时缓存，
 * 「拦截器先读、controller 再读」时第二次读拿不到内容（也无法在读之前校验大小上限）。
 * 本包装在构造时/首次读取时把 body 读入内存（不超过 {@code maxBodyBytes}，超限抛
 * {@link ApiKeyPayloadTooLargeException} → 413，由调用方转 413），之后每次
 * {@code getInputStream()}/{@code getReader()} 都从缓存的字节数组重新读取。</p>
 *
 * <p><b>form-urlencoded 参数还原（重要-3）</b>：构造时已把 body 从容器流里读走，
 * 容器 {@code getParameter*} 再解析表单体只能得到空流。因此对
 * {@code application/x-www-form-urlencoded} 请求，本包装按协议解析缓存 body 的
 * {@code key=value&...} 并覆写 {@code getParameterMap/getParameterValues/getParameterNames/getParameter}，
 * 把 query 参数在前、body 参数在后的 <b>多值</b>合并结果交给 Spring 参数绑定
 * （{@code _apikey} 一类 urlencoded POST 参数不再被吃掉）。非 urlencoded 请求所有
 * {@code getParameter*} 直接委派原请求（query 参数行为不变）。</p>
 *
 * <p>只用于非 multipart 请求；multipart 由容器解析（Spring {@code checkMultipart} 在
 * {@code applyPreHandle} 之前产出 {@code MultipartHttpServletRequest}），不走本包装。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class RepeatableReadRequestWrapper extends HttpServletRequestWrapper {

    /** 表单编码（含可选 charset 参数），大小写不敏感匹配 media type。 */
    private static final String FORM_URLENCODED = "application/x-www-form-urlencoded";

    /** query string URI 编码的系统属性名（默认 UTF-8，与 body charset 独立）。 */
    public static final String URI_CHARSET_PROPERTY = "app.apikey.uri-charset";

    /** 只处理表单参数的 HTTP 方法（与 Spring {@code FormContentFilter} 的 HTTP_METHODS 一致）。 */
    private static final Set<String> FORM_FILTER_METHODS = Set.of("PUT", "PATCH", "DELETE");

    private final byte[] body;

    /** 合并后的参数表（query 在前、body 在后，多值保序）；非 urlencoded 请求为 null（走原请求）。 */
    private final Map<String, String[]> mergedParameters;

    /**
     * @param request 原请求
     * @param maxBytes 允许的最大 body 字节数（超过抛 {@link ApiKeyPayloadTooLargeException}）
     * @throws IOException 读取出错
     */
    public RepeatableReadRequestWrapper(HttpServletRequest request, long maxBytes) throws IOException {
        this(request, maxBytes, uriCharset());
    }

    /**
     * 带显式 query URI 编码的构造（小项 1：由 {@link ApiKeyProperties#effectiveUriCharset()} 传入，
     * 使 application.yml 的 {@code app.apikey.uri-charset} 经 Spring 绑定生效；JVM 系统属性同名的
     * 优先级由 {@link ApiKeyProperties#effectiveUriCharset()} 决定）。
     *
     * @param request    原请求
     * @param maxBytes   允许的最大 body 字节数
     * @param uriCharset query string 的 URI 编码（null 回退 {@link #uriCharset()}）
     * @throws IOException 读取出错
     */
    public RepeatableReadRequestWrapper(HttpServletRequest request, long maxBytes, Charset uriCharset)
            throws IOException {
        super(request);
        this.body = readBody(request, maxBytes);
        Charset queryCharset = uriCharset == null ? uriCharset() : uriCharset;
        // 小项 3（PUT/PATCH/DELETE urlencoded 二次合并）：这些方法的表单体由 Spring FormContentFilter 解析
        // 并再包一层 FormContentRequestWrapper（它会合并 super.getParameterValues() + 自己解析的 body）。
        // 本包装若也解析 body 则同一 body 被合并两次 → 参数重复。故这些方法只由本包装提供 query 参数
        // （query 仍按 uriCharset 解析），body 交给 FormContentFilter 统一合并（query 在前、body 在后）。
        // 若部署禁用 spring.mvc.formcontent.filter.enabled，则 PUT/PATCH/DELETE 的 body 表单参数不可用
        // （已声明边界，见 docs 契约）。
        this.mergedParameters = isFormUrlEncoded(request) ? parseFormParameters(request, body, queryCharset,
                !FORM_FILTER_METHODS.contains(methodUpper(request))) : null;
    }

    /** 请求方法的规范化大写（null → 空串）。 */
    private static String methodUpper(HttpServletRequest request) {
        String method = request.getMethod();
        return method == null ? "" : method.toUpperCase(Locale.ROOT);
    }

    /**
     * 读取原始 body（受上限约束）：先看 Content-Length，超限直接抛，避免读到一半才发现；
     * 再按块读，字节数超过上限同样抛 413 异常。
     */
    private static byte[] readBody(HttpServletRequest request, long maxBytes) throws IOException {
        long declared = request.getContentLengthLong();
        if (declared > maxBytes) {
            throw new ApiKeyPayloadTooLargeException("请求体超过上限: " + declared + " > " + maxBytes);
        }
        byte[] buffer = new byte[8192];
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(declared > 0 ? (int) declared : 1024);
        try (java.io.InputStream in = request.getInputStream()) {
            int n;
            long total = 0;
            while ((n = in.read(buffer)) > 0) {
                total += n;
                if (total > maxBytes) {
                    throw new ApiKeyPayloadTooLargeException("请求体超过上限: " + total + " > " + maxBytes);
                }
                out.write(buffer, 0, n);
            }
        }
        return out.toByteArray();
    }

    /** 是否为 {@code application/x-www-form-urlencoded} 请求（忽略大小写与 charset 参数）。 */
    private static boolean isFormUrlEncoded(HttpServletRequest request) {
        String contentType = request.getContentType();
        if (contentType == null) {
            return false;
        }
        int semicolon = contentType.indexOf(';');
        String mediaType = (semicolon >= 0 ? contentType.substring(0, semicolon) : contentType)
                .trim().toLowerCase(Locale.ROOT);
        return FORM_URLENCODED.equals(mediaType);
    }

    /**
     * 解析 urlencoded 表单参数并合并 query 参数（复审第 3 条 / 4 条：不依赖容器 {@code getParameterMap()} 时序，
     * 且 <b>query 与 body 的字符集相互独立</b>）：
     * <ul>
     *     <li><b>query 参数直接从 {@code request.getQueryString()} 解析</b>（复用协议的
     *         {@code key=value&...} 解析 + {@code URLDecoder}，不调用容器的 {@code getParameterMap()}——
     *         后者在 body 流已被读取后的行为依赖容器实现，时序脆弱）；query 的编码由容器 URI 编码决定
     *         （{@link #uriCharset()}，默认 UTF-8，可由系统属性 {@code app.apikey.uri-charset} 配置），
     *         <b>与 body charset 无关</b>（原实现用 body charset 解 query 是错的：GBK body + UTF-8 query 会解乱）；</li>
     *     <li>body 参数按 {@code application/x-www-form-urlencoded} 协议用 {@code URLDecoder} 解析，
     *         字符集取请求 charset（{@code request.getCharacterEncoding()}，如 {@code charset=GBK}），
     *         未声明时默认 UTF-8；name 与 value 都按同一 body charset 解码；</li>
     *     <li>同名键合并为多值数组：query 值在前、body 值在后（与 Spring 自己的表单合并语义一致）。</li>
     *     <li><b>小项 3（PUT/PATCH/DELETE 防二次合并）</b>：这些方法的表单体由 Spring {@code FormContentFilter}
     *         （默认启用，order -9900）解析并再包一层；本包装在这些方法上<b>只解析 query</b>、不解析 body，
     *         避免同一 body 被两边各合并一次导致参数重复。此时本包装的 {@code getParameter*} 即 query
     *         结果，{@code FormContentFilter} 再合并 body（query 在前、body 在后）。若部署禁用
     *         {@code spring.mvc.formcontent.filter.enabled}，这些方法的 body 表单参数不保证可用（已声明边界）。</li>
     * </ul>
     *
     * @param parseBody 是否解析 body 表单参数（PUT/PATCH/DELETE 为 false，交给 FormContentFilter）
     */
    private static Map<String, String[]> parseFormParameters(HttpServletRequest request, byte[] body,
                                                              Charset queryCharset, boolean parseBody) {
        Charset bodyCharset = formCharset(request);
        Map<String, List<String>> collected = new LinkedHashMap<>();
        // 1) query 参数：独立 URI encoding（默认 UTF-8，不随 body charset 漂移）
        parseUrlEncodedInto(request.getQueryString(), queryCharset, collected);
        // 2) body 表单参数：按 body charset（request.getCharacterEncoding()）解码后追加（PUT/PATCH/DELETE 跳过）
        if (parseBody && body.length > 0) {
            String text = new String(body, bodyCharset);
            parseUrlEncodedInto(text, bodyCharset, collected);
        }
        Map<String, String[]> merged = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : collected.entrySet()) {
            merged.put(e.getKey(), e.getValue().toArray(new String[0]));
        }
        return Collections.unmodifiableMap(merged);
    }

    /**
     * 解析 {@code key=value&...} 文本并按 charset 解码后追加进 {@code collected}
     * （{@code +} 视为空格、%XX 按 charset 解码；非法 %XX 转义原样保留不抛错）。
     */
    private static void parseUrlEncodedInto(String text, Charset charset, Map<String, List<String>> collected) {
        if (text == null || text.isEmpty()) {
            return;
        }
        int pos = 0;
        while (pos <= text.length()) {
            int amp = text.indexOf('&', pos);
            String pair = amp < 0 ? text.substring(pos) : text.substring(pos, amp);
            if (!pair.isEmpty()) {
                int eq = pair.indexOf('=');
                String rawName = eq >= 0 ? pair.substring(0, eq) : pair;
                String rawValue = eq >= 0 ? pair.substring(eq + 1) : "";
                String name = formDecode(rawName, charset);
                String value = formDecode(rawValue, charset);
                collected.computeIfAbsent(name, k -> new java.util.ArrayList<>()).add(value);
            }
            if (amp < 0) {
                break;
            }
            pos = amp + 1;
        }
    }

    /**
     * query string 的 URI 编码（复审第 4 条：与 body charset 独立）：默认 UTF-8，可由系统属性
     * {@code app.apikey.uri-charset} 覆盖（如容器 {@code server.tomcat.uri-encoding} 改成其它编码时）；
     * <b>小项 1</b>：application.yml 的 {@code app.apikey.uri-charset} 由 Spring 绑定进
     * {@link ApiKeyProperties#effectiveUriCharset()}，生产调用方（Filter / 拦截器）传入该值；
     * 本静态方法只作为 JVM 系统属性兜底与无 Spring 场景的默认来源。非法/空白按默认 UTF-8。
     */
    static Charset uriCharset() {
        String configured = System.getProperty(URI_CHARSET_PROPERTY);
        if (configured != null && !configured.isBlank()) {
            try {
                return Charset.forName(configured.trim());
            } catch (RuntimeException ignored) {
                // 非法编码名：回退默认 UTF-8
            }
        }
        return StandardCharsets.UTF_8;
    }

    /** urlencoded body 的字符集（request charset）：请求带 charset 参数时取之，否则默认 UTF-8。 */
    private static Charset formCharset(HttpServletRequest request) {
        String encoding = request.getCharacterEncoding();
        if (encoding != null && !encoding.isBlank()) {
            try {
                return Charset.forName(encoding.trim());
            } catch (RuntimeException ignored) {
                // 非法编码名：回退 UTF-8
            }
        }
        return StandardCharsets.UTF_8;
    }

    /** 表单字段解码：{@code +} 视为空格、%XX 按指定 charset 解码（与 URLDecoder 一致，不抛错）。 */
    private static String formDecode(String raw, Charset charset) {
        try {
            return URLDecoder.decode(raw, charset);
        } catch (IllegalArgumentException e) {
            // 非法 %XX 转义：原样返回（不因畸形表单 500）
            return raw;
        }
    }

    /** 缓存的 body 字节（只读副本）。 */
    public byte[] getCachedBody() {
        return body.clone();
    }

    /** 缓存的 body 长度。 */
    public int getCachedBodyLength() {
        return body.length;
    }

    // ---------- 参数还原（重要-3：query + urlencoded body 合并，多值保序） ----------

    @Override
    public Map<String, String[]> getParameterMap() {
        if (mergedParameters == null) {
            return super.getParameterMap();
        }
        // 返回深拷贝（值数组逐个 clone）：调用方修改返回数组不得污染包装内部状态
        Map<String, String[]> copy = new LinkedHashMap<>(mergedParameters.size());
        for (Map.Entry<String, String[]> e : mergedParameters.entrySet()) {
            copy.put(e.getKey(), e.getValue().clone());
        }
        return Collections.unmodifiableMap(copy);
    }

    @Override
    public String[] getParameterValues(String name) {
        if (mergedParameters == null) {
            return super.getParameterValues(name);
        }
        String[] values = mergedParameters.get(name);
        return values == null ? null : values.clone();
    }

    @Override
    public String getParameter(String name) {
        if (mergedParameters == null) {
            return super.getParameter(name);
        }
        String[] values = mergedParameters.get(name);
        return values == null || values.length == 0 ? null : values[0];
    }

    @Override
    public Enumeration<String> getParameterNames() {
        if (mergedParameters == null) {
            return super.getParameterNames();
        }
        return Collections.enumeration(mergedParameters.keySet());
    }

    /** 供测试/调用方判断：本包装是否解析了 urlencoded 表单参数。 */
    public boolean hasFormParameters() {
        return mergedParameters != null;
    }

    @Override
    public ServletInputStream getInputStream() {
        ByteArrayInputStream delegate = new ByteArrayInputStream(body);
        return new ServletInputStream() {
            @Override
            public boolean isFinished() {
                return delegate.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(ReadListener readListener) {
                // 同步读：无需异步监听
            }

            @Override
            public int read() {
                return delegate.read();
            }

            @Override
            public int read(byte[] b, int off, int len) {
                return delegate.read(b, off, len);
            }
        };
    }

    @Override
    public BufferedReader getReader() {
        // 复审第 4 条：非法/不支持的 charset 兜底为 UTF-8（原实现 Charset.forName 抛 IllegalCharsetNameException /
        // UnsupportedCharsetException 会 500）
        Charset charset = formCharset(this);
        return new BufferedReader(new InputStreamReader(getInputStream(), charset));
    }

    @Override
    public int getContentLength() {
        return body.length;
    }

    @Override
    public long getContentLengthLong() {
        return body.length;
    }
}
