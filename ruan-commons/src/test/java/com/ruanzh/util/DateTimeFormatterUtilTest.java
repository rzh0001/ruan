package com.ruanzh.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DateTimeFormatterUtil 单元测试：格式化/解析的空值与异常边界。
 */
class DateTimeFormatterUtilTest {

    @Test
    void formatDefault_nullInput_returnsNull() {
        assertNull(DateTimeFormatterUtil.formatDefault((java.time.LocalDateTime) null));
    }

    @Test
    void formatDefault_formatsToIsoLikeString() {
        LocalDateTime dt = LocalDateTime.of(2024, 1, 2, 3, 4, 5);
        assertEquals("2024-01-02 03:04:05", DateTimeFormatterUtil.formatDefault(dt));
    }

    @Test
    void parseToLocalDateTime_roundTrip() {
        LocalDateTime dt = LocalDateTime.of(2025, 6, 7, 8, 9, 10);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        String text = DateTimeFormatterUtil.format(dt, formatter);
        assertEquals(dt, DateTimeFormatterUtil.parseToLocalDateTime(text, formatter));
    }

    @Test
    void safeParseToLocalDateTime_invalidInput_returnsNull() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        assertNull(DateTimeFormatterUtil.safeParseToLocalDateTime("not-a-date", formatter));
    }

    @Test
    void parseToLocalDateTime_nullInput_returnsNull() {
        assertNull(DateTimeFormatterUtil.parseToLocalDateTime(null,
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
    }
}
