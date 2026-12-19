package com.ruanzh;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link DateTimeConstants} 预定义 DateTimeFormatter 的格式化行为（验证格式实际产出，而非复述常量字面量）。
 */
class DateTimeConstantsTest {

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
}
