package com.ruanzh;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@link AppProperties}：前端 origin 读取与尾部斜杠归一化。
 */
class AppPropertiesTest {

    @Test
    void frontendUrlNoTrailingSlash_usesFrontendUrlWhenConfigured() {
        AppProperties props = new AppProperties();
        props.setHost("http://127.0.0.1:8000");
        props.setFrontendUrl("http://localhost:3000");

        assertEquals("http://localhost:3000", props.getFrontendUrlNoTrailingSlash());
    }

    @Test
    void frontendUrlNoTrailingSlash_stripsTrailingSlashes() {
        AppProperties props = new AppProperties();
        props.setFrontendUrl("http://localhost:3000/");
        assertEquals("http://localhost:3000", props.getFrontendUrlNoTrailingSlash());

        props.setFrontendUrl("http://localhost:3000///");
        assertEquals("http://localhost:3000", props.getFrontendUrlNoTrailingSlash());

        props.setFrontendUrl("  https://admin.example.com/  ");
        assertEquals("https://admin.example.com", props.getFrontendUrlNoTrailingSlash());
    }

    @Test
    void frontendUrlNoTrailingSlash_fallsBackToHostWhenFrontendUrlMissing() {
        AppProperties props = new AppProperties();
        props.setHost("https://legacy.example.com/");

        assertEquals("https://legacy.example.com", props.getFrontendUrlNoTrailingSlash());
    }

    @Test
    void stripTrailingSlash_handlesNullAndBlankNodes() {
        assertNull(AppProperties.stripTrailingSlash(null));
        assertEquals("", AppProperties.stripTrailingSlash(""));
        assertEquals("", AppProperties.stripTrailingSlash("///"));
        assertEquals("https://a.example.com", AppProperties.stripTrailingSlash("https://a.example.com"));
    }
}
