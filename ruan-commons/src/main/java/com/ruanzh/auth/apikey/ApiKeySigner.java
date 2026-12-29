package com.ruanzh.auth.apikey;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * API Key 签名算法（key + secret + HMAC 签名，钉死编码）。
 *
 * <ul>
 *     <li>secret 派生：客户端 {@code k = SHA-256(secret)} 得到 32 字节原始 key；
 *         服务端从库取 {@code secret_hash}=hex(SHA-256(secret))，hex decode 回 32 字节作 HMAC key；</li>
 *     <li>签名：{@code HMAC-SHA256(k, canonical)} → hex 小写；比较用
 *         {@link MessageDigest#isEqual(byte[], byte[])}（先校验 hex 长度/合法性）；</li>
 *     <li>canonical 串：{@code METHOD\npath\ncanonicalQuery\ntimestamp\nnonce\nbodyHash}；</li>
 *     <li>JSON/form：{@code bodyHash = SHA-256(raw body)}，空 body 用 {@code SHA-256("")}
 *         （{@link #EMPTY_SHA256_HEX}）；</li>
 *     <li>multipart/form-data：不签 raw body，{@code bodyHash = SHA-256(canonicalMultipartMeta)}，
 *         覆盖全部非文件字段与每个文件（fieldName + filename + size + SHA256(file)），
 *         使用长度前缀编码 + 转义 + 同名文件按 (filename, size, digest) 排序，杜绝规范歧义。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class ApiKeySigner {

    private ApiKeySigner() {
    }

    /** 空 body 的 SHA-256 hex（固定值，客户端与服务端共用）。 */
    public static final String EMPTY_SHA256_HEX =
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    private static final HexFormat HEX = HexFormat.of();

    /** 规范化 path 不得为 null；空/根路径归一为 "/"。 */
    public static String normalizePath(String path) {
        if (path == null || path.isEmpty()) {
            return "/";
        }
        // 去掉 query / fragment（调用方应传 getRequestURI，这里仅防御）
        int q = path.indexOf('?');
        if (q >= 0) {
            path = path.substring(0, q);
        }
        int f = path.indexOf('#');
        if (f >= 0) {
            path = path.substring(0, f);
        }
        if (path.isEmpty()) {
            return "/";
        }
        return path;
    }

    /**
     * canonicalQuery：参数按 name 字典序、同名按 value 序，{@code URLEncoder} 编码（空格={@code %20}），
     * 无 query 用空串；重复/空值参数按规则排序后拼接。
     *
     * <p>注意 {@link java.net.URLEncoder#encode(String, java.nio.charset.Charset)} 会把空格编为 {@code +}，
     * 这里统一替换为 {@code %20}，与客户端规则一致。</p>
     */
    public static String canonicalQuery(String rawQuery) {
        if (rawQuery == null || rawQuery.isEmpty()) {
            return "";
        }
        List<String[]> pairs = new ArrayList<>();
        for (String pair : rawQuery.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            String name = eq >= 0 ? pair.substring(0, eq) : pair;
            String value = eq >= 0 ? pair.substring(eq + 1) : "";
            pairs.add(new String[]{decodeLoose(name), decodeLoose(value)});
        }
        pairs.sort(Comparator.comparing((String[] p) -> p[0]).thenComparing(p -> p[1]));
        StringBuilder sb = new StringBuilder();
        for (String[] p : pairs) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(urlEncode(p[0])).append('=').append(urlEncode(p[1]));
        }
        return sb.toString();
    }

    private static String decodeLoose(String raw) {
        try {
            return java.net.URLDecoder.decode(raw, StandardCharsets.UTF_8);
        } catch (Exception e) {
            // 非法编码按原样处理（后续编码阶段仍会编码），不抛异常打断签名流程
            return raw;
        }
    }

    private static String urlEncode(String value) {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * 拼出 canonical 串：
     * {@code METHOD\npath\ncanonicalQuery\ntimestamp\nnonce\nbodyHash}。
     */
    public static String buildCanonical(String method, String path, String rawQuery,
                                        long timestamp, String nonce, String bodyHash) {
        String m = method == null ? "" : method.toUpperCase(Locale.ROOT);
        return m + "\n"
                + normalizePath(path) + "\n"
                + canonicalQuery(rawQuery) + "\n"
                + timestamp + "\n"
                + (nonce == null ? "" : nonce) + "\n"
                + (bodyHash == null ? EMPTY_SHA256_HEX : bodyHash);
    }

    /** SHA-256 的 hex 小写。 */
    public static String sha256Hex(byte[] data) {
        return sha256Hex(data, 0, data == null ? 0 : data.length);
    }

    /** 对 byte[] 区间求 SHA-256 hex 小写（流式摘要按块调用）。 */
    public static String sha256Hex(byte[] data, int offset, int length) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            if (data != null && length > 0) {
                md.update(data, offset, length);
            }
            return HEX.formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    /** 对 InputStream 求 SHA-256 hex 小写（不一次读入内存）。 */
    public static String sha256Hex(java.io.InputStream in) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            return HEX.formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    /** 对文件求 SHA-256 hex 小写。 */
    public static String sha256Hex(Path path) throws IOException {
        try (java.io.InputStream in = Files.newInputStream(path)) {
            return sha256Hex(in);
        }
    }

    /** bodyHash：raw body 的 SHA-256 hex；空 body 用固定值 {@link #EMPTY_SHA256_HEX}。 */
    public static String bodyHash(byte[] rawBody) {
        if (rawBody == null || rawBody.length == 0) {
            return EMPTY_SHA256_HEX;
        }
        return sha256Hex(rawBody);
    }

    /**
     * 计算 {@code secret_hash = hex(SHA-256(secret))}（库里只存它，不存明文）。
     */
    public static String secretHash(String secret) {
        return sha256Hex(secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 用 hex decode 后的 32 字节 secret_hash 作 HMAC key，对 canonical 求 HMAC-SHA256，输出 hex 小写。
     */
    public static String sign(String secretHashHex, String canonical) {
        byte[] key = decodeSecretHash(secretHashHex);
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"));
            byte[] out = mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8));
            return HEX.formatHex(out);
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 不可用", e);
        }
    }

    /**
     * hex decode secret_hash 回 32 字节。要求 64 位合法 hex，否则抛 {@link IllegalArgumentException}。
     */
    public static byte[] decodeSecretHash(String secretHashHex) {
        if (secretHashHex == null || secretHashHex.length() != 64) {
            throw new IllegalArgumentException("secret_hash 必须是 64 位 hex");
        }
        try {
            byte[] bytes = HEX.parseHex(secretHashHex);
            if (bytes.length != 32) {
                throw new IllegalArgumentException("secret_hash 解码后必须是 32 字节");
            }
            return bytes;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("secret_hash 非法 hex", e);
        }
    }

    /**
     * 恒定时间比较两个签名的 hex 字符串。
     *
     * <p>先校验 hex 长度与合法性（不合法直接 false），再用 {@link MessageDigest#isEqual} 比较字节。</p>
     */
    public static boolean verifySignature(String expectedHex, String actualHex) {
        if (!isLowerHex(expectedHex) || !isLowerHex(actualHex)) {
            return false;
        }
        if (expectedHex.length() != actualHex.length()) {
            return false;
        }
        try {
            return MessageDigest.isEqual(HEX.parseHex(expectedHex), HEX.parseHex(actualHex));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** 校验是否为偶数长度的 hex 串（大小写不敏感地判合法，但调用方签名输出应为小写）。 */
    public static boolean isLowerHex(String value) {
        if (value == null || value.isEmpty() || (value.length() & 1) != 0) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean digit = c >= '0' && c <= '9';
            boolean lower = c >= 'a' && c <= 'f';
            if (!digit && !lower) {
                return false;
            }
        }
        return true;
    }

    // ---------- multipart canonicalMultipartMeta ----------

    /**
     * multipart 的非文件字段（name → value 列表，同名可重复）。
     *
     * @param name    字段名
     * @param values  该字段的全部值（同名多值按提交顺序保留）
     */
    public record MultipartField(String name, List<String> values) {
    }

    /**
     * multipart 的文件摘要项。
     *
     * @param fieldName 表单字段名
     * @param filename  原始文件名
     * @param size      字节数
     * @param sha256Hex 文件内容的 SHA-256 hex 小写
     */
    public record MultipartFileMeta(String fieldName, String filename, long size, String sha256Hex) {
    }

    /**
     * canonicalMultipartMeta 的确定性编码（长度前缀 + 转义 + 同名文件排序），防规范歧义。
     *
     * <p>编码规则（写死，客户端须一致）：</p>
     * <ul>
     *     <li>非文件字段：每个 (name, values) 先按 name 字典序、同名按 values 列表逐值按字典序排序；
     *         每个值编码为 {@code F:<len>:<escapedName>=<len>:<escapedValue>\n}；</li>
     *     <li>文件项：按 (fieldName, filename, size, sha256Hex) 排序（同名/同文件名的多文件也因此有唯一顺序），
     *         编码为 {@code U:<len>:<escapedField>\n<len>:<escapedFilename>\n<size>\n<sha256>\n}；</li>
     *     <li>转义：{@code \} → {@code \\}，{@code \n} → {@code \n}（字面反斜杠 n），避免字段内容含换行/冒号
     *         时产生歧义；长度前缀为 UTF-8 字节长度（十进制）。</li>
     * </ul>
     *
     * <p>字段与文件合并后整体以固定前缀区分（F/U），因此字段名为空或文件名含 {@code =} 时仍无歧义。</p>
     */
    public static String canonicalMultipartMeta(List<MultipartField> fields, List<MultipartFileMeta> files) {
        List<String> encoded = new ArrayList<>();
        if (fields != null) {
            List<MultipartField> sortedFields = new ArrayList<>(fields);
            sortedFields.sort(Comparator.comparing(MultipartField::name, Comparator.nullsFirst(Comparator.naturalOrder())));
            for (MultipartField field : sortedFields) {
                List<String> values = field.values() == null ? List.of() : new ArrayList<>(field.values());
                values.sort(Comparator.nullsFirst(Comparator.naturalOrder()));
                for (String value : values) {
                    encoded.add(encodeItem("F", field.name(), value));
                }
            }
        }
        if (files != null) {
            List<MultipartFileMeta> sortedFiles = new ArrayList<>(files);
            sortedFiles.sort(Comparator.comparing(MultipartFileMeta::fieldName, Comparator.nullsFirst(Comparator.naturalOrder()))
                    .thenComparing(MultipartFileMeta::filename, Comparator.nullsFirst(Comparator.naturalOrder()))
                    .thenComparingLong(MultipartFileMeta::size)
                    .thenComparing(MultipartFileMeta::sha256Hex, Comparator.nullsFirst(Comparator.naturalOrder())));
            for (MultipartFileMeta file : sortedFiles) {
                encoded.add("U:" + lenPrefix(file.fieldName()) + ":" + escape(file.fieldName()) + "\n"
                        + lenPrefix(file.filename()) + ":" + escape(file.filename()) + "\n"
                        + file.size() + "\n"
                        + file.sha256Hex() + "\n");
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String item : encoded) {
            sb.append(item);
        }
        return sb.toString();
    }

    /** bodyHash for multipart = SHA-256(canonicalMultipartMeta) 的 hex 小写。 */
    public static String multipartBodyHash(List<MultipartField> fields, List<MultipartFileMeta> files) {
        String meta = canonicalMultipartMeta(fields, files);
        return sha256Hex(meta.getBytes(StandardCharsets.UTF_8));
    }

    private static String encodeItem(String tag, String name, String value) {
        return tag + ":" + lenPrefix(name) + ":" + escape(name) + "=" + lenPrefix(value) + ":" + escape(value) + "\n";
    }

    private static int lenPrefix(String value) {
        return value == null ? 0 : value.getBytes(StandardCharsets.UTF_8).length;
    }

    /** 转义反斜杠与换行，防止字段内容伪造分隔符。 */
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\n", "\\n");
    }

    /**
     * 从 multipart 字段名/值/文件重算 bodyHash（服务端验签用）。
     *
     * @param fields 非文件字段
     * @param files  文件（已解析为元数据）
     */
    public static String multipartBodyHashOf(List<MultipartField> fields, List<MultipartFileMeta> files) {
        return multipartBodyHash(fields, files);
    }

    /** 便捷：将流读成 SHA-256 后返回文件元数据。 */
    public static MultipartFileMeta fileMeta(String fieldName, String filename, long size, java.io.InputStream in)
            throws IOException {
        return new MultipartFileMeta(fieldName, filename, size, sha256Hex(in));
    }

    /** 便捷：把 {@code Map<String, List<String>>} 字段表转为排序稳定的字段列表。 */
    public static List<MultipartField> fieldsOf(Map<String, List<String>> valuesByField) {
        List<MultipartField> fields = new ArrayList<>();
        if (valuesByField != null) {
            for (Map.Entry<String, List<String>> e : valuesByField.entrySet()) {
                fields.add(new MultipartField(e.getKey(), e.getValue() == null ? List.of() : new ArrayList<>(e.getValue())));
            }
        }
        return fields;
    }

    /** 将字节数组写入 ByteArrayOutputStream 的小工具（避免单测重复样板）。 */
    static byte[] concat(byte[]... parts) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            for (byte[] part : parts) {
                out.write(part);
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
