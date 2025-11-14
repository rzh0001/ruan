package com.ruanzh;

import java.time.format.DateTimeFormatter;

/**
 * DateTimeConstants 日期时间工具类
 *
 * @author ruanzh
 * @since 1.0
 */
public class DateTimeConstants {

    // 日期格式
    public static final String DATE_PATTERN = "yyyy-MM-dd";
    public static final String DATE_COMPACT_PATTERN = "yyyyMMdd";
    public static final String DATE_SLASH_PATTERN = "yyyy/MM/dd";
    public static final String DATE_CHINESE_PATTERN = "yyyy年MM月dd日";

    // 时间格式
    public static final String TIME_PATTERN = "HH:mm:ss";
    public static final String TIME_COMPACT_PATTERN = "HHmmss";
    public static final String TIME_WITHOUT_SECONDS_PATTERN = "HH:mm";

    // 日期时间格式
    public static final String DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    public static final String DATETIME_COMPACT_PATTERN = "yyyyMMddHHmmss";
    public static final String DATETIME_T_PATTERN = "yyyy-MM-dd'T'HH:mm:ss";
    public static final String DATETIME_SLASH_PATTERN = "yyyy/MM/dd HH:mm:ss";
    public static final String DATETIME_CHINESE_PATTERN = "yyyy年MM月dd日 HH:mm:ss";
    public static final String DATETIME_DETAILED_PATTERN = "yyyy-MM-dd HH:mm:ss.SSS";

    // 邮件相关格式
    public static final String EMAIL_DATETIME_PATTERN = "yyyy年MM月dd日 HH:mm";
    public static final String EMAIL_DATE_PATTERN = "yyyy年MM月dd日";

    // 文件名相关格式
    public static final String FILENAME_DATETIME_PATTERN = "yyyyMMdd_HHmmss";
    public static final String FILENAME_TIMESTAMP_PATTERN = "yyyyMMddHHmmssSSS";

    // 日志相关格式
    public static final String LOG_DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss.SSS";

    // 预定义的 DateTimeFormatter 实例
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DATE_PATTERN);
    public static final DateTimeFormatter DATE_COMPACT_FORMATTER = DateTimeFormatter.ofPattern(DATE_COMPACT_PATTERN);
    public static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern(DATETIME_PATTERN);
    public static final DateTimeFormatter DATETIME_COMPACT_FORMATTER = DateTimeFormatter.ofPattern(DATETIME_COMPACT_PATTERN);
    public static final DateTimeFormatter DATETIME_DETAILED_FORMATTER = DateTimeFormatter.ofPattern(DATETIME_DETAILED_PATTERN);
    public static final DateTimeFormatter EMAIL_DATETIME_FORMATTER = DateTimeFormatter.ofPattern(EMAIL_DATETIME_PATTERN);
    public static final DateTimeFormatter FILENAME_DATETIME_FORMATTER = DateTimeFormatter.ofPattern(FILENAME_DATETIME_PATTERN);
    public static final DateTimeFormatter FILENAME_TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern(FILENAME_TIMESTAMP_PATTERN);
    public static final DateTimeFormatter LOG_DATETIME_FORMATTER = DateTimeFormatter.ofPattern(LOG_DATETIME_PATTERN);

    // 时区常量
    public static final String DEFAULT_TIMEZONE = "Asia/Shanghai";
    public static final String UTC_TIMEZONE = "UTC";

    private DateTimeConstants() {
        // 防止实例化
    }
}
