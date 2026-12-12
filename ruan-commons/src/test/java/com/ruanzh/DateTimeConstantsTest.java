package com.ruanzh;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link DateTimeConstants} 格式常量与预定义 DateTimeFormatter 行为。
 */
class DateTimeConstantsTest {

    @Test
    void patternConstants_matchExpectedFormats() {
        assertEquals("yyyy-MM-dd", DateTimeConstants.DATE_PATTERN);
        assertEquals("yyyyMMdd", DateTimeConstants.DATE_COMPACT_PATTERN);
        assertEquals("yyyy/MM/dd", DateTimeConstants.DATE_SLASH_PATTERN);
        assertEquals("yyyy年MM月dd日", DateTimeConstants.DATE_CHINESE_PATTERN);
        assertEquals("HH:mm:ss", DateTimeConstants.TIME_PATTERN);
        assertEquals("HHmmss", DateTimeConstants.TIME_COMPACT_PATTERN);
        assertEquals("HH:mm", DateTimeConstants.TIME_WITHOUT_SECONDS_PATTERN);
        assertEquals("yyyy-MM-dd HH:mm:ss", DateTimeConstants.DATETIME_PATTERN);
        assertEquals("yyyyMMddHHmmss", DateTimeConstants.DATETIME_COMPACT_PATTERN);
        assertEquals("yyyy-MM-dd'T'HH:mm:ss", DateTimeConstants.DATETIME_T_PATTERN);
        assertEquals("yyyy/MM/dd HH:mm:ss", DateTimeConstants.DATETIME_SLASH_PATTERN);
        assertEquals("yyyy年MM月dd日 HH:mm:ss", DateTimeConstants.DATETIME_CHINESE_PATTERN);
        assertEquals("yyyy-MM-dd HH:mm:ss.SSS", DateTimeConstants.DATETIME_DETAILED_PATTERN);
        assertEquals("yyyy年MM月dd日 HH:mm", DateTimeConstants.EMAIL_DATETIME_PATTERN);
        assertEquals("yyyy年MM月dd日", DateTimeConstants.EMAIL_DATE_PATTERN);
        assertEquals("yyyyMMdd_HHmmss", DateTimeConstants.FILENAME_DATETIME_PATTERN);
        assertEquals("yyyyMMddHHmmssSSS", DateTimeConstants.FILENAME_TIMESTAMP_PATTERN);
        assertEquals("yyyy-MM-dd HH:mm:ss.SSS", DateTimeConstants.LOG_DATETIME_PATTERN);
        assertEquals("Asia/Shanghai", DateTimeConstants.DEFAULT_TIMEZONE);
        assertEquals("UTC", DateTimeConstants.UTC_TIMEZONE);
    }

    @Test
    void formatters_produceExpectedOutput() {
        LocalDateTime dt = LocalDateTime.of(2025, 3, 4, 5, 6, 7, 123_000_000);
        assertEquals("2025-03-04", dt.format(DateTimeConstants.DATE_FORMATTER));
        assertEquals("20250304", dt.format(DateTimeConstants.DATE_COMPACT_FORMATTER));
        assertEquals("2025-03-04 05:06:07", dt.format(DateTimeConstants.DATETIME_FORMATTER));
        assertEquals("20250304050607", dt.format(DateTimeConstants.DATETIME_COMPACT_FORMATTER));
        assertEquals("2025-03-04 05:06:07.123", dt.format(DateTimeConstants.DATETIME_DETAILED_FORMATTER));
        assertEquals("2025年03月04日 05:06", dt.format(DateTimeConstants.EMAIL_DATETIME_FORMATTER));
        assertEquals("20250304_050607", dt.format(DateTimeConstants.FILENAME_DATETIME_FORMATTER));
        assertEquals("20250304050607123", dt.format(DateTimeConstants.FILENAME_TIMESTAMP_FORMATTER));
        assertEquals("2025-03-04 05:06:07.123", dt.format(DateTimeConstants.LOG_DATETIME_FORMATTER));
    }

    @Test
    void constructor_isPrivateAndPreventsInstantiation() throws Exception {
        Constructor<DateTimeConstants> constructor = DateTimeConstants.class.getDeclaredConstructor();
        assertTrue(java.lang.reflect.Modifier.isPrivate(constructor.getModifiers()));
        constructor.setAccessible(true);
        assertNotNull(constructor.newInstance());
    }
}
