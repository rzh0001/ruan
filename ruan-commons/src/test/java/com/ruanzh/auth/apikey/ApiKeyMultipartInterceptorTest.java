package com.ruanzh.auth.apikey;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RedisUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockMultipartHttpServletRequest;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * §6 用例 6/11：multipart 上传按 canonicalMultipartMeta（全字段 + 每文件 fieldName/filename/size/SHA256，
 * 长度前缀 + 转义 + 排序）重算；字段篡改/文件摘要不一致/超大拒绝；controller 仍能读文件流。
 */
class ApiKeyMultipartInterceptorTest {

    private static final String KEY = "pk_8f3a1b2c9d0e1f2a";
    private static final String SECRET = "sk_0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static final String CODE = "pm:attachment:upload";

    @RequirePermission(CODE)
    @OperationLog(module = "m", action = "a")
    public void uploadEndpoint() {
    }

    private Map<String, Object> redisStore;
    private ApiKeyInterceptor interceptor;
    private final UUID keyId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();

    @BeforeEach
    void setUp() throws Exception {
        redisStore = new HashMap<>();
        interceptor = newInterceptor(new ApiKeyProperties());
    }

    /** 按给定 properties 构建拦截器（复用同一组 mock 依赖；多套用例只换配置）。 */
    private ApiKeyInterceptor newInterceptor(ApiKeyProperties properties) throws Exception {
        RedisUtil redisUtil = mockRedis();
        IpUtil ipUtil = mock(IpUtil.class);
        when(ipUtil.getIpAddress(org.mockito.ArgumentMatchers.any())).thenReturn("10.0.0.1");
        ApiKeyEndpointRegistry registry = new ApiKeyEndpointRegistry(null);
        registry.registerForTest(ApiKeyMultipartInterceptorTest.class.getDeclaredMethod("uploadEndpoint"), CODE);
        ApiKeyAuthenticator authenticator = new ApiKeyAuthenticator() {
            @Override
            public ApiKeyCredential resolveCredential(String apiKeyPublic) {
                return KEY.equals(apiKeyPublic) ? new ApiKeyCredential(keyId, KEY, accountId,
                        ApiKeySigner.secretHash(SECRET), Set.of(CODE), false, false, null, 1) : null;
            }

            @Override
            public LoginAccount buildLoginAccount(UUID id) {
                LoginAccount a = new LoginAccount();
                a.setId(id);
                return a;
            }

            @Override
            public void touchLastUsed(UUID id) {
            }
        };
        return new ApiKeyInterceptor(properties, authenticator, redisUtil, ipUtil, registry,
                new tools.jackson.databind.ObjectMapper());
    }

    private RedisUtil mockRedis() {
        RedisUtil redisUtil = mock(RedisUtil.class);
        when(redisUtil.isAvailable()).thenReturn(true);
        when(redisUtil.get(anyString())).thenAnswer(inv -> redisStore.get(inv.getArgument(0)));
        when(redisUtil.setIfAbsentOrThrow(anyString(), anyString(), anyLong())).thenAnswer(inv -> {
            String k = inv.getArgument(0);
            if (redisStore.containsKey(k)) {
                return false;
            }
            redisStore.put(k, inv.getArgument(1));
            return true;
        });
        when(redisUtil.hasKeyOrThrow(anyString())).thenAnswer(inv -> redisStore.containsKey(inv.getArgument(0)));
        when(redisUtil.incrementWithExpireOrThrow(anyString(), anyLong(), anyLong())).thenReturn(1L);
        return redisUtil;
    }

    private HandlerMethod handler() throws Exception {
        Method m = ApiKeyMultipartInterceptorTest.class.getDeclaredMethod("uploadEndpoint");
        return new HandlerMethod(this, m);
    }

    private MockMultipartHttpServletRequest uploadRequest(String fieldValue, String fileAContent, String nonce,
                                                           long timestamp) {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/file/sys-file/upload");
        request.setQueryString("projectId=42");
        request.setContentType("multipart/form-data; boundary=xyz");
        // query 与表单字段名不同（projectId 仅在 query；表单字段为 name/description）：
        // query 已单独进 canonicalQuery，meta 只含表单字段（阻断-3）
        Map<String, String[]> params = new LinkedHashMap<>();
        params.put("name", new String[]{"demo"});
        params.put("description", new String[]{fieldValue});
        request.setParameters(params);
        request.addFile(new MockMultipartFile("file", "a.txt", "text/plain", fileAContent.getBytes(StandardCharsets.UTF_8)));
        request.addFile(new MockMultipartFile("file", "b.txt", "text/plain", "hello-b".getBytes(StandardCharsets.UTF_8)));
        return request;
    }

    /** 客户端用“原始（签名时）字段与文件”计算 bodyHash（meta 仅表单字段，不含 query 参数）。 */
    private String clientHash(String fieldValue, String fileAContent) {
        List<ApiKeySigner.MultipartField> fields = List.of(
                new ApiKeySigner.MultipartField("name", List.of("demo")),
                new ApiKeySigner.MultipartField("description", List.of(fieldValue)));
        List<ApiKeySigner.MultipartFileMeta> files = List.of(
                new ApiKeySigner.MultipartFileMeta("file", "a.txt", fileAContent.getBytes(StandardCharsets.UTF_8).length,
                        ApiKeySigner.sha256Hex(fileAContent.getBytes(StandardCharsets.UTF_8))),
                new ApiKeySigner.MultipartFileMeta("file", "b.txt", "hello-b".getBytes(StandardCharsets.UTF_8).length,
                        ApiKeySigner.sha256Hex("hello-b".getBytes(StandardCharsets.UTF_8))));
        return ApiKeySigner.multipartBodyHash(fields, files);
    }

    private void signHeaders(MockMultipartHttpServletRequest request, String bodyHash, long timestamp, String nonce) {
        String canonical = ApiKeySigner.buildCanonical(request.getMethod(), request.getRequestURI(),
                request.getQueryString(), timestamp, nonce, bodyHash);
        request.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        request.addHeader(ApiKeyAuth.HEADER_SIGNATURE, ApiKeySigner.sign(ApiKeySigner.secretHash(SECRET), canonical));
        request.addHeader(ApiKeyAuth.HEADER_TIMESTAMP, String.valueOf(timestamp));
        request.addHeader(ApiKeyAuth.HEADER_NONCE, nonce);
    }

    @Test
    void multipart_validFieldsAndFiles_pass_andControllerStillReadsFileStream() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "ab".repeat(16);
        MockMultipartHttpServletRequest request = uploadRequest("42", "hello-a", nonce, now);
        signHeaders(request, clientHash("42", "hello-a"), now, nonce);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, resp, handler()),
                "multipart 全字段 + 每文件摘要一致必须通过: " + resp.getStatus() + " " + resp.getContentAsString());
        assertNotNull(request.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY));

        // controller 仍能读文件流（拦截器只读取摘要，不消费流）
        assertEquals("hello-a", new String(request.getFile("file").getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        assertEquals(2, request.getMultiFileMap().get("file").size(), "多文件均保留");
    }

    @Test
    void multipart_fieldTamperedAfterSign_401() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "cd".repeat(16);
        // 客户端签名时 projectId=42；攻击者把等长值改成 43 后重发
        MockMultipartHttpServletRequest request = uploadRequest("43", "hello-a", nonce, now);
        signHeaders(request, clientHash("42", "hello-a"), now, nonce);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler()), "等长字段篡改必须被拒");
        assertEquals(401, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("验签失败"), resp.getContentAsString());
    }

    @Test
    void multipart_fileDigestMismatch_401() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "ef".repeat(16);
        // 签名按 hello-a，实际文件内容被改成 hello-x（等长）
        MockMultipartHttpServletRequest request = uploadRequest("42", "hello-x", nonce, now);
        signHeaders(request, clientHash("42", "hello-a"), now, nonce);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler()), "文件摘要不一致必须被拒");
        assertEquals(401, resp.getStatus());
    }

    @Test
    void multipart_fileRenamedAfterSign_401() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "01".repeat(16);
        MockMultipartHttpServletRequest request = uploadRequest("42", "hello-a", nonce, now);
        // 文件 b.txt 改名为 c.txt（重建请求：同字段同内容，仅改文件名）
        MockMultipartHttpServletRequest renamed = uploadRequest("42", "hello-a", nonce, now);
        request = renamed;
        request.getMultiFileMap().clear();
        request.addFile(new MockMultipartFile("file", "a.txt", "text/plain", "hello-a".getBytes(StandardCharsets.UTF_8)));
        request.addFile(new MockMultipartFile("file", "c.txt", "text/plain", "hello-b".getBytes(StandardCharsets.UTF_8)));
        signHeaders(request, clientHash("42", "hello-a"), now, nonce);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler()), "文件名变更必须被拒（文件名参与摘要）");
        assertEquals(401, resp.getStatus());
    }

    @Test
    void multipart_missingFileOrExtraField_401() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "02".repeat(16);
        MockMultipartHttpServletRequest request = uploadRequest("42", "hello-a", nonce, now);
        // 实际只上传一个文件（b.txt）未在签名中体现
        request.getMultiFileMap().clear();
        request.addFile(new MockMultipartFile("file", "a.txt", "text/plain", "hello-a".getBytes(StandardCharsets.UTF_8)));
        signHeaders(request, clientHash("42", "hello-a"), now, nonce);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler()), "实际文件集合与签名不一致必须被拒");
        assertEquals(401, resp.getStatus());
    }

    // ---------- 阻断-3：query 参数不得进入 canonicalMultipartMeta ----------

    @Test
    void multipart_queryParamNotInMeta_clientSignsFormFieldsOnly_querySignedSeparately_passes() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "03".repeat(16);
        // URL 带 ?projectId=42；multipart 表单字段只有 name/description（不含 projectId）。
        // Spring 7 的 getParameterMap() 会把 query 参数 projectId 合并进来 → 旧代码 meta 混入 projectId 导致验签失败。
        MockMultipartHttpServletRequest request = formOnlyRequest("projectId=42",
                Map.of("name", new String[]{"demo"}, "description", new String[]{"hello"}),
                "hello-a", nonce, now);
        String formMeta = clientHashOf(List.of(
                        new ApiKeySigner.MultipartField("name", List.of("demo")),
                        new ApiKeySigner.MultipartField("description", List.of("hello"))),
                List.of(new ApiKeySigner.MultipartFileMeta("file", "a.txt",
                        "hello-a".getBytes(StandardCharsets.UTF_8).length,
                        ApiKeySigner.sha256Hex("hello-a".getBytes(StandardCharsets.UTF_8)))));
        signHeaders(request, formMeta, now, nonce);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, resp, handler()),
                "meta 只含表单字段、query 单独进 canonicalQuery 必须验签通过: " + resp.getStatus() + " "
                        + resp.getContentAsString());
    }

    @Test
    void multipart_queryParamTampered_401() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "04".repeat(16);
        MockMultipartHttpServletRequest request = formOnlyRequest("projectId=42",
                Map.of("name", new String[]{"demo"}),
                "hello-a", nonce, now);
        String formMeta = clientHashOf(List.of(new ApiKeySigner.MultipartField("name", List.of("demo"))),
                List.of(new ApiKeySigner.MultipartFileMeta("file", "a.txt",
                        "hello-a".getBytes(StandardCharsets.UTF_8).length,
                        ApiKeySigner.sha256Hex("hello-a".getBytes(StandardCharsets.UTF_8)))));
        // 签名按 projectId=42，实际请求改成 projectId=43（query 篡改）→ query 参与 canonicalQuery，必须 401
        String canonical = ApiKeySigner.buildCanonical("POST", "/api/file/sys-file/upload", "projectId=43",
                now, nonce, formMeta);
        request.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        request.addHeader(ApiKeyAuth.HEADER_SIGNATURE, ApiKeySigner.sign(ApiKeySigner.secretHash(SECRET), canonical));
        request.addHeader(ApiKeyAuth.HEADER_TIMESTAMP, String.valueOf(now));
        request.addHeader(ApiKeyAuth.HEADER_NONCE, nonce);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler()), "query 篡改必须被拒");
        assertEquals(401, resp.getStatus());
    }

    /**
     * 相对「标准容器解析出 Part」的请求：getParts() 返回表单 part（submittedFileName 为 null，含与 query
     * 同名的 projectId 表单字段）与文件 part，且 getParameterMap() 仍合并 query（模拟 Spring 7
     * StandardMultipartHttpServletRequest 行为）；只有按 part 枚举才能得到「只含表单字段」的 meta。
     */
    @Test
    void multipart_getPartsPresent_excludesQueryAndFileParts_usesFormPartsOnly() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "05".repeat(16);
        PartAwareMultipartRequest request = new PartAwareMultipartRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/file/sys-file/upload");
        request.setQueryString("projectId=42");
        request.setContentType("multipart/form-data; boundary=xyz");
        // 模拟 Spring 7：getParameterMap() 合并了 query（projectId=42）与表单字段 name=demo
        Map<String, String[]> params = new LinkedHashMap<>();
        params.put("projectId", new String[]{"42"});
        params.put("name", new String[]{"demo"});
        request.setParameters(params);
        request.addFile(new MockMultipartFile("file", "a.txt", "text/plain",
                "hello-a".getBytes(StandardCharsets.UTF_8)));
        request.setParts(List.of(
                new StubPart("name", null, "demo"),
                new StubPart("file", "a.txt", "hello-a"),
                new StubPart("projectId", null, "form-value")));

        String formMeta = clientHashOf(List.of(
                        new ApiKeySigner.MultipartField("name", List.of("demo")),
                        new ApiKeySigner.MultipartField("projectId", List.of("form-value"))),
                List.of(new ApiKeySigner.MultipartFileMeta("file", "a.txt", 7,
                        ApiKeySigner.sha256Hex("hello-a".getBytes(StandardCharsets.UTF_8)))));
        signHeaders(request, formMeta, now, nonce);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, resp, handler()),
                "只取表单 part（不含 query 与文件 part）必须通过: " + resp.getStatus() + " " + resp.getContentAsString());
    }

    // ---------- 小项 4：getParts 抛 IllegalStateException / UnsupportedOperationException 回退参数表（不 500） ----------

    @Test
    void multipart_getPartsThrowsIllegalStateException_fallsBackToParameters_no500() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "06".repeat(16);
        MockMultipartHttpServletRequest request = partsThrowingRequest(new IllegalStateException("not multipart"),
                nonce, now);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, resp, handler()),
                "getParts 抛 IllegalStateException 必须回退参数表并正常验签（不得 500/503）: "
                        + resp.getStatus() + " " + resp.getContentAsString());
        assertEquals(200, resp.getStatus());
        assertNotNull(request.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY));
    }

    @Test
    void multipart_getPartsThrowsUnsupportedOperationException_fallsBackToParameters_no500() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "07".repeat(16);
        MockMultipartHttpServletRequest request = partsThrowingRequest(
                new UnsupportedOperationException("parts unsupported"), nonce, now);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, resp, handler()),
                "getParts 抛 UnsupportedOperationException 必须回退参数表（不得 500）: "
                        + resp.getStatus() + " " + resp.getContentAsString());
        assertEquals(200, resp.getStatus());
    }

    /**
     * 构造一个 getParts() 抛指定异常的 multipart 请求：参数表（不含 query）为 name=demo/description=42、
     * 文件 a.txt 内容 hello-a；按「参数表 - query」口径签名应通过（回退路径只排除 query 参数名）。
     */
    private MockMultipartHttpServletRequest partsThrowingRequest(RuntimeException toThrow,
                                                                  String nonce, long timestamp) {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest() {
            @Override
            public java.util.Collection<jakarta.servlet.http.Part> getParts() {
                throw toThrow;
            }
        };
        request.setMethod("POST");
        request.setRequestURI("/api/file/sys-file/upload");
        request.setQueryString("projectId=42");
        request.setContentType("multipart/form-data; boundary=xyz");
        Map<String, String[]> params = new LinkedHashMap<>();
        params.put("name", new String[]{"demo"});
        params.put("description", new String[]{"42"});
        params.put("projectId", new String[]{"42"});
        request.setParameters(params);
        request.addFile(new MockMultipartFile("file", "a.txt", "text/plain", "hello-a".getBytes(StandardCharsets.UTF_8)));

        String formMeta = clientHashOf(
                List.of(new ApiKeySigner.MultipartField("name", List.of("demo")),
                        new ApiKeySigner.MultipartField("description", List.of("42"))),
                List.of(new ApiKeySigner.MultipartFileMeta("file", "a.txt", 7,
                        ApiKeySigner.sha256Hex("hello-a".getBytes(StandardCharsets.UTF_8)))));
        signHeaders(request, formMeta, timestamp, nonce);
        return request;
    }

    /**
     * 小项 4：part 文本编码协议——请求显式声明 charset（{@code request.getCharacterEncoding()}）时按其解码；
     * 未声明时固定 UTF-8。这里声明 GBK、part 文本以 GBK 字节提交，签名按解码后的中文计算 → 验签通过。
     */
    @Test
    void multipart_formPartText_usesRequestCharacterEncoding_whenDeclared() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "08".repeat(16);
        PartAwareMultipartRequest request = new PartAwareMultipartRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/file/sys-file/upload");
        request.setContentType("multipart/form-data; boundary=xyz; charset=GBK");
        request.setCharacterEncoding("GBK");
        request.setParameters(Map.of("name", new String[]{"张三"}));
        request.addFile(new MockMultipartFile("file", "a.txt", "text/plain",
                "hello-a".getBytes(StandardCharsets.UTF_8)));
        // GBK 编码的 part 文本（"张三"）
        byte[] gbkBytes = "张三".getBytes(java.nio.charset.Charset.forName("GBK"));
        jakarta.servlet.http.Part gbkPart = new StubPartBytes("name", null, gbkBytes);
        request.setParts(List.of(gbkPart,
                new StubPart("file", "a.txt", "hello-a")));

        String formMeta = clientHashOf(
                List.of(new ApiKeySigner.MultipartField("name", List.of("张三"))),
                List.of(new ApiKeySigner.MultipartFileMeta("file", "a.txt", 7,
                        ApiKeySigner.sha256Hex("hello-a".getBytes(StandardCharsets.UTF_8)))));
        signHeaders(request, formMeta, now, nonce);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, resp, handler()),
                "part 文本按 request encoding 解码必须验签通过: " + resp.getStatus() + " " + resp.getContentAsString());
    }

    /** 原始字节版 Part（用于指定编码的 part 文本）。 */
    private static final class StubPartBytes implements jakarta.servlet.http.Part {
        private final String name;
        private final byte[] content;

        StubPartBytes(String name, String submittedFileName, byte[] content) {
            this.name = name;
            this.content = content;
        }

        @Override
        public java.io.InputStream getInputStream() {
            return new java.io.ByteArrayInputStream(content);
        }

        @Override
        public String getContentType() {
            return null;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public long getSize() {
            return content.length;
        }

        @Override
        public String getSubmittedFileName() {
            return null;
        }

        @Override
        public void write(String fileName) {
        }

        @Override
        public void delete() {
        }

        @Override
        public String getHeader(String name) {
            return null;
        }

        @Override
        public java.util.Collection<String> getHeaders(String name) {
            return List.of();
        }

        @Override
        public java.util.Collection<String> getHeaderNames() {
            return List.of();
        }
    }

    private MockMultipartHttpServletRequest formOnlyRequest(String queryString, Map<String, String[]> formParams,
                                                             String fileContent, String nonce, long timestamp) {
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/file/sys-file/upload");
        request.setQueryString(queryString);
        request.setContentType("multipart/form-data; boundary=xyz");
        Map<String, String[]> params = new LinkedHashMap<>();
        // 模拟 Spring 7 getParameterMap 合并 query：projectId=42 来自 query，表单字段 name/description 来自表单
        params.putAll(formParams);
        for (String pair : queryString.replaceFirst("^\\?", "").split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                params.put(pair.substring(0, eq), new String[]{pair.substring(eq + 1)});
            }
        }
        request.setParameters(params);
        request.addFile(new MockMultipartFile("file", "a.txt", "text/plain", fileContent.getBytes(StandardCharsets.UTF_8)));
        return request;
    }

    private String clientHashOf(List<ApiKeySigner.MultipartField> fields, List<ApiKeySigner.MultipartFileMeta> files) {
        return ApiKeySigner.multipartBodyHash(fields, files);
    }

    /** 带真实 Part 语义的 multipart 请求（MockMultipartHttpServletRequest 的 getParts 默认空）。 */
    private static final class PartAwareMultipartRequest extends MockMultipartHttpServletRequest {
        private List<jakarta.servlet.http.Part> parts = List.of();

        void setParts(List<jakarta.servlet.http.Part> parts) {
            this.parts = parts;
        }

        @Override
        public java.util.Collection<jakarta.servlet.http.Part> getParts() {
            return parts;
        }
    }

    private static final class StubPart implements jakarta.servlet.http.Part {
        private final String name;
        private final String submittedFileName;
        private final String content;

        StubPart(String name, String submittedFileName, String content) {
            this.name = name;
            this.submittedFileName = submittedFileName;
            this.content = content;
        }

        @Override
        public java.io.InputStream getInputStream() {
            return new java.io.ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public String getContentType() {
            return null;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public long getSize() {
            return content.getBytes(StandardCharsets.UTF_8).length;
        }

        @Override
        public String getSubmittedFileName() {
            return submittedFileName;
        }

        @Override
        public void write(String fileName) {
        }

        @Override
        public void delete() {
        }

        @Override
        public String getHeader(String name1) {
            return null;
        }

        @Override
        public java.util.Collection<String> getHeaders(String name1) {
            return List.of();
        }

        @Override
        public java.util.Collection<String> getHeaderNames() {
            return List.of();
        }
    }

    /**
     * 小项 2（复审）：multipart 无 part 的回退路径用 {@code properties.effectiveUriCharset()} 解码 query 参数名
     * （Spring 绑定 yml 的 app.apikey.uri-charset），不再只读 JVM 系统属性。
     *
     * <p>构造：yml 绑定值 uriCharset=GBK（不设系统属性）；query string 用 GBK 编码的「你」=42
     * （%C4%E3=42）；参数表（模拟 Spring 7 合并 query+form）含 {@code 你}、{@code name}、{@code description}；
     * getParts() 抛 IllegalStateException 走回退路径。若 query 名按 GBK 解码 → 正确排除 {@code 你} →
     * meta 仅 name/description → 与客户端签名一致通过；若错误地按 UTF-8 解 → 「你」解成乱码未被排除 →
     * meta 多出 {@code 你} → 验签 401。</p>
     */
    @Test
    void multipart_fallbackQueryName_usesBoundUriCharsetFromYml_gbk() throws Exception {
        ApiKeyProperties gbkProps = new ApiKeyProperties();
        gbkProps.setUriCharset("GBK");
        ApiKeyInterceptor gbkInterceptor = newInterceptor(gbkProps);

        long now = System.currentTimeMillis();
        String nonce = "09".repeat(16);
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest() {
            @Override
            public java.util.Collection<jakarta.servlet.http.Part> getParts() {
                throw new IllegalStateException("not multipart");
            }
        };
        request.setMethod("POST");
        request.setRequestURI("/api/file/sys-file/upload");
        // GBK 编码的 query 参数名「你」=%C4%E3 → 值 42
        request.setQueryString("%C4%E3=42");
        request.setContentType("multipart/form-data; boundary=xyz");
        Map<String, String[]> params = new LinkedHashMap<>();
        params.put("name", new String[]{"demo"});
        params.put("description", new String[]{"42"});
        params.put("\u4f60", new String[]{"42"}); // 与 query 同名（GBK 解出的「你」）
        request.setParameters(params);
        request.addFile(new MockMultipartFile("file", "a.txt", "text/plain", "hello-a".getBytes(StandardCharsets.UTF_8)));

        // 客户端按「表单项不含 query 参数名」签名（只有 name/description，没有「你」）
        String formMeta = clientHashOf(
                List.of(new ApiKeySigner.MultipartField("name", List.of("demo")),
                        new ApiKeySigner.MultipartField("description", List.of("42"))),
                List.of(new ApiKeySigner.MultipartFileMeta("file", "a.txt", 7,
                        ApiKeySigner.sha256Hex("hello-a".getBytes(StandardCharsets.UTF_8)))));
        signHeaders(request, formMeta, now, nonce);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(gbkInterceptor.preHandle(request, resp, handler()),
                "yml 绑定 uriCharset=GBK 时 query 名按 GBK 解码并排除，验签必须通过（若按 UTF-8 解会 401）: "
                        + resp.getStatus() + " " + resp.getContentAsString());
        assertEquals(200, resp.getStatus());
    }

    /**
     * 小项 2（复审）对照：同一 GBK 请求但 properties 为默认 UTF-8（未绑定）→ query 名被按 UTF-8 解码成乱码，
     * 无法排除 {@code 你} → meta 多出字段 → 验签 401。证明该用例依赖的是「绑定值」而非碰巧通过。
     */
    @Test
    void multipart_fallbackQueryName_defaultUtf8Charset_differentResult() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "0a".repeat(16);
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest() {
            @Override
            public java.util.Collection<jakarta.servlet.http.Part> getParts() {
                throw new IllegalStateException("not multipart");
            }
        };
        request.setMethod("POST");
        request.setRequestURI("/api/file/sys-file/upload");
        request.setQueryString("%C4%E3=42");
        request.setContentType("multipart/form-data; boundary=xyz");
        Map<String, String[]> params = new LinkedHashMap<>();
        params.put("name", new String[]{"demo"});
        params.put("description", new String[]{"42"});
        params.put("\u4f60", new String[]{"42"});
        request.setParameters(params);
        request.addFile(new MockMultipartFile("file", "a.txt", "text/plain", "hello-a".getBytes(StandardCharsets.UTF_8)));
        String formMeta = clientHashOf(
                List.of(new ApiKeySigner.MultipartField("name", List.of("demo")),
                        new ApiKeySigner.MultipartField("description", List.of("42"))),
                List.of(new ApiKeySigner.MultipartFileMeta("file", "a.txt", 7,
                        ApiKeySigner.sha256Hex("hello-a".getBytes(StandardCharsets.UTF_8)))));
        signHeaders(request, formMeta, now, nonce);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler()),
                "默认 UTF-8 下 query 名解码不同、{@code 你} 未排除 → 验签应失败（对照，证明用例依赖绑定值）");
        assertEquals(401, resp.getStatus());
    }
}
