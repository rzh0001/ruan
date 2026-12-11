package com.ruanzh.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RandomUtils 单元测试：长度、字符集约束与非法参数边界。
 */
class RandomUtilsTest {

    private final RandomUtils utils = new RandomUtils();

    @Test
    void randomString_respectsRequestedLength() {
        assertEquals(16, utils.randomString(16).length());
    }

    @Test
    void randomString_customCharSet_onlyUsesProvidedCharacters() {
        String result = utils.randomString(40, "ab");

        assertTrue(result.matches("[ab]{40}"));
    }

    @Test
    void randomNumeric_onlyContainsDigits() {
        assertTrue(utils.randomNumeric(32).matches("[0-9]{32}"));
    }

    @Test
    void randomAlpha_onlyContainsLetters() {
        assertTrue(utils.randomAlpha(32).matches("[A-Za-z]{32}"));
    }

    @Test
    void randomString_nonPositiveLength_throws() {
        assertThrows(IllegalArgumentException.class, () -> utils.randomString(0));
        assertThrows(IllegalArgumentException.class, () -> utils.randomString(-1));
    }
}
