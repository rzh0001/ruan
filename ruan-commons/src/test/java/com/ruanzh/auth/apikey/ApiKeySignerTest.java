package com.ruanzh.auth.apikey;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 签名算法验收用例（§6 用例 1/2）：签名向量、HMAC 编码、canonical 串、恒定时间比较、multipart canonicalMeta。
 *
 * @author ruanzh
 * @since 1.0
 */
class ApiKeySignerTest {

    private static final String SECRET = "sk_0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    // ---------- 用例 1：签名向量（给定 secret/canonical 串，验签通过；改任一字段失败） ----------

    @Test
    void signVector_knownAnswer() throws Exception {
        // 密钥派生：k = SHA-256(secret)（32 字节）；secret_hash = hex(k)
        String secretHash = ApiKeySigner.secretHash(SECRET);
        assertEquals(64, secretHash.length());
        assertEquals(sha256Hex(SECRET.getBytes(StandardCharsets.UTF_8)), secretHash);

        String canonical = ApiKeySigner.buildCanonical("POST", "/api/system/account", "b=2&a=1",
                1700000000000L, "0123456789abcdef0123456789abcdef", ApiKeySigner.EMPTY_SHA256_HEX);
        String sig = ApiKeySigner.sign(secretHash, canonical);
        assertEquals(64, sig.length(), "签名输出 hex 小写 64 位");
        assertTrue(sig.chars().allMatch(c -> (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f')), "签名必须小写 hex");

        // 服务端验签：同 canonical 通过
        assertTrue(ApiKeySigner.verifySignature(ApiKeySigner.sign(secretHash, canonical), sig));

        // 改任一字段失败：method / path / query / timestamp / nonce / bodyHash
        assertFalse(ApiKeySigner.verifySignature(ApiKeySigner.sign(secretHash,
                ApiKeySigner.buildCanonical("GET", "/api/system/account", "b=2&a=1",
                        1700000000000L, "0123456789abcdef0123456789abcdef", ApiKeySigner.EMPTY_SHA256_HEX)), sig));
        assertFalse(ApiKeySigner.verifySignature(ApiKeySigner.sign(secretHash,
                ApiKeySigner.buildCanonical("POST", "/api/system/account2", "b=2&a=1",
                        1700000000000L, "0123456789abcdef0123456789abcdef", ApiKeySigner.EMPTY_SHA256_HEX)), sig));
        assertFalse(ApiKeySigner.verifySignature(ApiKeySigner.sign(secretHash,
                ApiKeySigner.buildCanonical("POST", "/api/system/account", "a=1&b=2&c=3",
                        1700000000000L, "0123456789abcdef0123456789abcdef", ApiKeySigner.EMPTY_SHA256_HEX)), sig));
        assertFalse(ApiKeySigner.verifySignature(ApiKeySigner.sign(secretHash,
                ApiKeySigner.buildCanonical("POST", "/api/system/account", "b=2&a=1",
                        1700000000001L, "0123456789abcdef0123456789abcdef", ApiKeySigner.EMPTY_SHA256_HEX)), sig));
        assertFalse(ApiKeySigner.verifySignature(ApiKeySigner.sign(secretHash,
                ApiKeySigner.buildCanonical("POST", "/api/system/account", "b=2&a=1",
                        1700000000000L, "99999999999999999999999999999999", ApiKeySigner.EMPTY_SHA256_HEX)), sig));
        assertFalse(ApiKeySigner.verifySignature(ApiKeySigner.sign(secretHash,
                ApiKeySigner.buildCanonical("POST", "/api/system/account", "b=2&a=1",
                        1700000000000L, "0123456789abcdef0123456789abcdef", ApiKeySigner.sha256Hex("x".getBytes(StandardCharsets.UTF_8)))), sig));
    }

    @Test
    void signVector_hexDecodeSecretHashAsHmacKey() throws Exception {
        // 用例 2：HMAC 编码 —— 客户端 k = SHA-256(secret) 得 32 字节，服务端从 secret_hash hex decode 回 32 字节作 key
        String secretHash = ApiKeySigner.secretHash(SECRET);
        byte[] decoded = ApiKeySigner.decodeSecretHash(secretHash);
        assertEquals(32, decoded.length);
        assertTrue(MessageDigest.isEqual(decoded, sha256(SECRET.getBytes(StandardCharsets.UTF_8))));
        assertEquals(64, secretHash.length(), "secret_hash 为 64 位小写 hex");

        // 与独立实现的 HMAC-SHA256 交叉验证
        String canonical = "POST\n/api/x\n\n1700000000000\nnonce\n" + ApiKeySigner.EMPTY_SHA256_HEX;
        String expected = hmacHex(decoded, canonical);
        assertEquals(expected, ApiKeySigner.sign(secretHash, canonical), "服务端签名必须与客户端独立实现一致");
    }

    @Test
    void decodeSecretHash_rejectsMalformed() {
        assertThrows(IllegalArgumentException.class, () -> ApiKeySigner.decodeSecretHash(null));
        assertThrows(IllegalArgumentException.class, () -> ApiKeySigner.decodeSecretHash("abc"));
        assertThrows(IllegalArgumentException.class, () -> ApiKeySigner.decodeSecretHash("zz".repeat(32)));
        assertThrows(IllegalArgumentException.class, () -> ApiKeySigner.decodeSecretHash("0".repeat(63)));
    }

    @Test
    void verifySignature_rejectsBadHexAndConstantTimeCompare() {
        String secretHash = ApiKeySigner.secretHash(SECRET);
        String canonical = ApiKeySigner.buildCanonical("GET", "/api/x", null, 1L, "n", ApiKeySigner.EMPTY_SHA256_HEX);
        String sig = ApiKeySigner.sign(secretHash, canonical);
        assertTrue(ApiKeySigner.verifySignature(sig, sig));
        assertFalse(ApiKeySigner.verifySignature(sig, sig.toUpperCase()), "大写 hex 不接受（签名输出必须小写）");
        assertFalse(ApiKeySigner.verifySignature(sig, sig + "0"), "长度不同直接失败");
        assertFalse(ApiKeySigner.verifySignature("zz" + sig.substring(2), sig), "非法 hex 直接失败");
        assertFalse(ApiKeySigner.verifySignature(null, sig));
        assertFalse(ApiKeySigner.verifySignature(sig, null));
    }

    // ---------- canonical 编码 ----------

    @Test
    void canonical_querySorted_urlEncoded_spacesAsPercent20() {
        assertEquals("", ApiKeySigner.canonicalQuery(null));
        assertEquals("", ApiKeySigner.canonicalQuery(""));
        assertEquals("a=1&b=2", ApiKeySigner.canonicalQuery("b=2&a=1"));
        // 同名按 value 排序；空格编码为 %20 而不是 +
        assertEquals("q=hello%20world&q=z", ApiKeySigner.canonicalQuery("q=z&q=hello+world"));
        // 空值参数保留
        assertEquals("a=&b=2", ApiKeySigner.canonicalQuery("a&b=2"));
        // 中文 URL 编码
        assertEquals("%E4%B8%AD%E6%96%87=%E5%80%BC", ApiKeySigner.canonicalQuery("%E4%B8%AD%E6%96%87=%E5%80%BC"));
    }

    @Test
    void canonical_buildsSixLinesAndNormalizesPathAndMethod() {
        String c = ApiKeySigner.buildCanonical("post", "/api/x/", null, 5L, "n", null);
        assertEquals("POST\n/api/x/\n\n5\nn\n" + ApiKeySigner.EMPTY_SHA256_HEX, c);
        assertEquals("/", ApiKeySigner.normalizePath(null));
        assertEquals("/", ApiKeySigner.normalizePath(""));
        assertEquals("/api/x", ApiKeySigner.normalizePath("/api/x?y=1#z"));
    }

    @Test
    void bodyHash_emptyUsesFixedEmptySha256() {
        assertEquals(ApiKeySigner.EMPTY_SHA256_HEX, ApiKeySigner.bodyHash(null));
        assertEquals(ApiKeySigner.EMPTY_SHA256_HEX, ApiKeySigner.bodyHash(new byte[0]));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", ApiKeySigner.EMPTY_SHA256_HEX);
        assertEquals(sha256Hex("abc".getBytes(StandardCharsets.UTF_8)),
                ApiKeySigner.bodyHash("abc".getBytes(StandardCharsets.UTF_8)));
    }

    // ---------- 阮老师注意项 ②：canonicalMultipartMeta 长度前缀/转义/同名文件排序 ----------

    @Test
    void canonicalMultipartMeta_isDeterministicAndOrderIndependent() {
        List<ApiKeySigner.MultipartField> fieldsA = new ArrayList<>(List.of(
                new ApiKeySigner.MultipartField("projectId", List.of("42")),
                new ApiKeySigner.MultipartField("name", List.of("demo"))));
        List<ApiKeySigner.MultipartField> fieldsB = new ArrayList<>(List.of(
                new ApiKeySigner.MultipartField("name", List.of("demo")),
                new ApiKeySigner.MultipartField("projectId", List.of("42"))));
        List<ApiKeySigner.MultipartFileMeta> files = List.of(
                new ApiKeySigner.MultipartFileMeta("file", "b.txt", 3, ApiKeySigner.sha256Hex("bbb".getBytes(StandardCharsets.UTF_8))),
                new ApiKeySigner.MultipartFileMeta("file", "a.txt", 3, ApiKeySigner.sha256Hex("aaa".getBytes(StandardCharsets.UTF_8))));
        List<ApiKeySigner.MultipartFileMeta> filesReversed = new ArrayList<>(files);
        java.util.Collections.reverse(filesReversed);

        String metaA = ApiKeySigner.canonicalMultipartMeta(fieldsA, files);
        String metaB = ApiKeySigner.canonicalMultipartMeta(fieldsB, filesReversed);
        assertEquals(metaA, metaB, "字段/文件顺序不影响 canonicalMultipartMeta（排序后编码）");
        assertEquals(ApiKeySigner.multipartBodyHash(fieldsA, files), ApiKeySigner.multipartBodyHash(fieldsB, filesReversed));
    }

    @Test
    void canonicalMultipartMeta_fieldTamperChangesHash_sameFileContentDifferentNameChangesHash() {
        List<ApiKeySigner.MultipartField> f1 = List.of(new ApiKeySigner.MultipartField("projectId", List.of("42")));
        List<ApiKeySigner.MultipartField> f2 = List.of(new ApiKeySigner.MultipartField("projectId", List.of("43")));
        List<ApiKeySigner.MultipartFileMeta> noFiles = List.of();
        assertNotEquals(ApiKeySigner.multipartBodyHash(f1, noFiles), ApiKeySigner.multipartBodyHash(f2, noFiles),
                "等长修改字段值必须改变 hash（用例 11）");

        String digest = ApiKeySigner.sha256Hex("same".getBytes(StandardCharsets.UTF_8));
        String h1 = ApiKeySigner.multipartBodyHash(f1, List.of(new ApiKeySigner.MultipartFileMeta("file", "a.txt", 4, digest)));
        String h2 = ApiKeySigner.multipartBodyHash(f1, List.of(new ApiKeySigner.MultipartFileMeta("file", "b.txt", 4, digest)));
        assertNotEquals(h1, h2, "同内容不同文件名必须不同 hash");
        String h3 = ApiKeySigner.multipartBodyHash(f1, List.of(new ApiKeySigner.MultipartFileMeta("file", "a.txt", 4,
                ApiKeySigner.sha256Hex("diff".getBytes(StandardCharsets.UTF_8)))));
        assertNotEquals(h1, h3, "文件内容摘要不同必须不同 hash");
        String h4 = ApiKeySigner.multipartBodyHash(f1, List.of(new ApiKeySigner.MultipartFileMeta("other", "a.txt", 4, digest)));
        assertNotEquals(h1, h4, "文件字段名不同必须不同 hash");
    }

    @Test
    void canonicalMultipartMeta_escapingPreventsDelimiterInjection() {
        // 字段名/值含换行、等号、反斜杠时不会与「字段分隔符」混淆：不同内容得到不同编码
        List<ApiKeySigner.MultipartField> a = List.of(new ApiKeySigner.MultipartField("a", List.of("b=c")));
        List<ApiKeySigner.MultipartField> b = List.of(new ApiKeySigner.MultipartField("a=b", List.of("c")));
        assertNotEquals(ApiKeySigner.canonicalMultipartMeta(a, null), ApiKeySigner.canonicalMultipartMeta(b, null),
                "字段名/值含 '=' 时长度前缀编码不得产生歧义");

        List<ApiKeySigner.MultipartField> newlineValue = List.of(new ApiKeySigner.MultipartField("a", List.of("x\ny=1")));
        List<ApiKeySigner.MultipartField> twoItems = List.of(
                new ApiKeySigner.MultipartField("a", List.of("x")),
                new ApiKeySigner.MultipartField("a", List.of("y=1")));
        assertNotEquals(ApiKeySigner.canonicalMultipartMeta(newlineValue, null),
                ApiKeySigner.canonicalMultipartMeta(twoItems, null), "值中换行必须转义，不得被当作新字段");

        String meta = ApiKeySigner.canonicalMultipartMeta(
                List.of(new ApiKeySigner.MultipartField("n", List.of("v"))), List.of());
        assertTrue(meta.contains("F:"), "字段项编码带 F 前缀");
        assertTrue(meta.endsWith("\n"), "编码项以换行结束");
    }

    @Test
    void canonicalMultipartMeta_handlesNullAndMultiValuedFields() {
        assertEquals("", ApiKeySigner.canonicalMultipartMeta(null, null));
        List<ApiKeySigner.MultipartField> multi = List.of(
                new ApiKeySigner.MultipartField("tag", List.of("b", "a")));
        List<ApiKeySigner.MultipartField> multiSorted = List.of(
                new ApiKeySigner.MultipartField("tag", List.of("a", "b")));
        assertEquals(ApiKeySigner.canonicalMultipartMeta(multi, null),
                ApiKeySigner.canonicalMultipartMeta(multiSorted, null), "同名多值按值排序");
    }

    @Test
    void fieldsOf_convertsMapStable() {
        java.util.Map<String, java.util.List<String>> map = new java.util.LinkedHashMap<>();
        map.put("b", List.of("2"));
        map.put("a", List.of("1", "0"));
        List<ApiKeySigner.MultipartField> fields = ApiKeySigner.fieldsOf(map);
        assertEquals(2, fields.size());
        assertTrue(fields.stream().anyMatch(f -> f.name().equals("a") && f.values().equals(List.of("1", "0"))));
        assertTrue(ApiKeySigner.fieldsOf(null).isEmpty());
    }

    @Test
    void streamAndPathHash_sameAsBytesHash(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tempDir) throws Exception {
        byte[] content = "hello api key".getBytes(StandardCharsets.UTF_8);
        java.nio.file.Path file = tempDir.resolve("a.bin");
        java.nio.file.Files.write(file, content);
        assertEquals(ApiKeySigner.sha256Hex(content), ApiKeySigner.sha256Hex(java.nio.file.Files.newInputStream(file)));
        assertEquals(ApiKeySigner.sha256Hex(content), ApiKeySigner.sha256Hex(file));
        assertEquals(ApiKeySigner.sha256Hex(content), ApiKeySigner.fileMeta("f", "a.bin", content.length,
                java.nio.file.Files.newInputStream(file)).sha256Hex());
        assertEquals(ApiKeySigner.sha256Hex(content), ApiKeySigner.sha256Hex(content, 0, content.length));
    }

    // ---------- 工具 ----------

    private static String sha256Hex(byte[] data) {
        return HexFormat.of().formatHex(sha256(data));
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hmacHex(byte[] key, String canonical) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
