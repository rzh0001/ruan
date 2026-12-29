package com.ruanzh.auth.apikey;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.mock.env.MockEnvironment;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 小项 1（uriCharset）：{@code app.apikey.uri-charset} 必须能经 Spring 属性绑定生效
 * （原实现只读 JVM 系统属性，application.yml 里写不生效）。
 *
 * <p>验证三件事：</p>
 * <ul>
 *     <li>{@code Binder} 把 {@code app.apikey.uri-charset=GBK} 绑定进 {@link ApiKeyProperties#getUriCharset()}；</li>
 *     <li>{@link ApiKeyProperties#effectiveUriCharset()} 返回 GBK，且 {@link RepeatableReadRequestWrapper}
 *         用该值解码 query（不依赖 JVM 系统属性）；</li>
 *     <li>JVM 系统属性同名优先（便于容器部署覆盖），非法编码名回退 UTF-8。</li>
 * </ul>
 */
class ApiKeyPropertiesBindingTest {

    @AfterEach
    void clearSystemProperty() {
        System.clearProperty(RepeatableReadRequestWrapper.URI_CHARSET_PROPERTY);
    }

    @Test
    void springBinder_bindsUriCharsetFromYamlProperty() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("app.apikey.uri-charset", "GBK")
                .withProperty("app.apikey.time-window-ms", "120000");
        ApiKeyProperties properties = Binder.get(env).bind("app.apikey", ApiKeyProperties.class).get();

        assertEquals("GBK", properties.getUriCharset(), "Spring 属性绑定必须读到 app.apikey.uri-charset");
        assertEquals(120_000L, properties.getTimeWindowMs());
        assertEquals("GBK", properties.effectiveUriCharset().name(), "effectiveUriCharset 使用绑定值");
    }

    @Test
    void defaultWithoutConfig_isUtf8() {
        ApiKeyProperties properties = new ApiKeyProperties();
        assertEquals(StandardCharsets.UTF_8, properties.effectiveUriCharset(), "默认 UTF-8");
    }

    @Test
    void systemPropertyOverridesBoundValue_andInvalidFallsBackUtf8() {
        System.setProperty(RepeatableReadRequestWrapper.URI_CHARSET_PROPERTY, "GB18030");
        ApiKeyProperties properties = new ApiKeyProperties();
        properties.setUriCharset("GBK");
        assertEquals("GB18030", properties.effectiveUriCharset().name(),
                "JVM 系统属性 app.apikey.uri-charset 优先于绑定值（部署覆盖）");

        System.setProperty(RepeatableReadRequestWrapper.URI_CHARSET_PROPERTY, "not-a-charset-!!");
        assertEquals("GBK", properties.effectiveUriCharset().name(),
                "系统属性非法时回退绑定的 uri-charset");

        properties.setUriCharset("also-not-a-charset-!!");
        assertEquals(StandardCharsets.UTF_8, properties.effectiveUriCharset(), "都非法时回退 UTF-8");
    }

    /**
     * 端到端：绑定值经构造器传入 RepeatableReadRequestWrapper 后，query 按 GBK 解码（无需系统属性）。
     */
    @Test
    void boundUriCharset_usedByWrapperToDecodeQuery() throws Exception {
        MockEnvironment env = new MockEnvironment().withProperty("app.apikey.uri-charset", "GBK");
        ApiKeyProperties properties = Binder.get(env).bind("app.apikey", ApiKeyProperties.class).get();

        org.springframework.mock.web.MockHttpServletRequest request =
                new org.springframework.mock.web.MockHttpServletRequest("POST", "/api/x");
        request.setContentType("application/x-www-form-urlencoded");
        request.setQueryString("q=%C4%E3"); // GBK「你」
        request.setContent("a=1".getBytes(StandardCharsets.UTF_8));

        // 旧路径（无参构造）只读系统属性 → 默认 UTF-8 解出乱码；新路径传入绑定值 → 正确解出「你」
        RepeatableReadRequestWrapper wrapped =
                new RepeatableReadRequestWrapper(request, 1024, properties.effectiveUriCharset());
        assertEquals("你", wrapped.getParameter("q"), "uri-charset 经 Spring 绑定后 query 按 GBK 解码");
    }
}
