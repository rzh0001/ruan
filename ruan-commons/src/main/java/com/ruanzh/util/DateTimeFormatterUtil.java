package com.ruanzh.util;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

/**
 * DateTimeFormatterUtil 日期时间格式化工具类
 *
 * @author ruanzh
 * @since 1.0
 */
public class DateTimeFormatterUtil {

    // ==================== 日期时间格式字符串常量 ====================
    public static final String PATTERN_YYYY_MM_DD = "yyyy-MM-dd";
    public static final String PATTERN_YYYY_MM_DD_HH_MM_SS = "yyyy-MM-dd HH:mm:ss";
    public static final String PATTERN_YYYY_MM_DD_HH_MM = "yyyy-MM-dd HH:mm";
    public static final String PATTERN_YYYYMMDD = "yyyyMMdd";
    public static final String PATTERN_YYYYMMDDHHMMSS = "yyyyMMddHHmmss";
    public static final String PATTERN_HH_MM_SS = "HH:mm:ss";
    public static final String PATTERN_HH_MM = "HH:mm";
    public static final String PATTERN_ISO_DATE_TIME = "yyyy-MM-dd'T'HH:mm:ss";
    public static final String PATTERN_YYYY_MM_DD_CN = "yyyy年MM月dd日";
    public static final String PATTERN_YYYY_MM_DD_HH_MM_SS_CN = "yyyy年MM月dd日 HH时mm分ss秒";

    // ==================== 预定义的常用格式化器 ====================
    public static final DateTimeFormatter YYYY_MM_DD = DateTimeFormatter.ofPattern(PATTERN_YYYY_MM_DD);
    public static final DateTimeFormatter YYYY_MM_DD_HH_MM_SS = DateTimeFormatter.ofPattern(PATTERN_YYYY_MM_DD_HH_MM_SS);
    public static final DateTimeFormatter YYYY_MM_DD_HH_MM = DateTimeFormatter.ofPattern(PATTERN_YYYY_MM_DD_HH_MM);
    public static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern(PATTERN_YYYYMMDD);
    public static final DateTimeFormatter YYYYMMDDHHMMSS = DateTimeFormatter.ofPattern(PATTERN_YYYYMMDDHHMMSS);
    public static final DateTimeFormatter HH_MM_SS = DateTimeFormatter.ofPattern(PATTERN_HH_MM_SS);
    public static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern(PATTERN_HH_MM);
    public static final DateTimeFormatter YYYY_MM_DD_CN = DateTimeFormatter.ofPattern(PATTERN_YYYY_MM_DD_CN);
    public static final DateTimeFormatter YYYY_MM_DD_HH_MM_SS_CN = DateTimeFormatter.ofPattern(PATTERN_YYYY_MM_DD_HH_MM_SS_CN);

    public static final DateTimeFormatter ISO_DATE_TIME = DateTimeFormatter.ofPattern(PATTERN_ISO_DATE_TIME);
    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter ISO_TIME = DateTimeFormatter.ISO_LOCAL_TIME;

    private DateTimeFormatterUtil() {
        // 工具类，防止实例化
    }

    // ==================== LocalDateTime 相关方法 ====================

    /**
     * 获取默认格式
     *
     * @return DateTimeFormatter
     */
    public static DateTimeFormatter getDefaultDateTimeFormatter() {
        return YYYY_MM_DD_HH_MM_SS;
    }

    public static DateTimeFormatter getDefaultDateFormatter() {
        return YYYY_MM_DD;
    }

    public static DateTimeFormatter getDefaultTimeFormatter() {
        return HH_MM_SS;
    }

    /**
     * 格式化 LocalDateTime 为字符串
     *
     * @param dateTime  LocalDateTime 对象
     * @param formatter 格式化器
     * @return 格式化后的字符串，如果为null返回null
     */
    public static String format(LocalDateTime dateTime,
                                DateTimeFormatter formatter) {
        return dateTime != null ? dateTime.format(formatter) : null;
    }

    /**
     * 格式化 LocalDateTime 为默认格式 (yyyy-MM-dd HH:mm:ss)
     *
     * @param dateTime LocalDateTime 对象
     * @return 格式化后的字符串
     */
    public static String formatDefault(LocalDateTime dateTime) {
        return format(dateTime, getDefaultDateTimeFormatter());
    }

    /**
     * 解析字符串为 LocalDateTime
     *
     * @param dateTimeStr 日期时间字符串
     * @param formatter   格式化器
     * @return LocalDateTime 对象
     * @throws DateTimeParseException 如果解析失败
     */
    public static LocalDateTime parseToLocalDateTime(String dateTimeStr,
                                                     DateTimeFormatter formatter) {
        return dateTimeStr != null ? LocalDateTime.parse(dateTimeStr, formatter) : null;
    }

    /**
     * 安全解析字符串为 LocalDateTime
     *
     * @param dateTimeStr 日期时间字符串
     * @param formatter   格式化器
     * @return LocalDateTime 对象，解析失败返回null
     */
    public static LocalDateTime safeParseToLocalDateTime(String dateTimeStr,
                                                         DateTimeFormatter formatter) {
        try {
            return parseToLocalDateTime(dateTimeStr, formatter);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // ==================== LocalDate 相关方法 ====================

    /**
     * 格式化 LocalDate 为字符串
     *
     * @param date      LocalDate 对象
     * @param formatter 格式化器
     * @return 格式化后的字符串
     */
    public static String format(LocalDate date,
                                DateTimeFormatter formatter) {
        return date != null ? date.format(formatter) : null;
    }

    /**
     * 格式化 LocalDate 为默认格式 (yyyy-MM-dd)
     *
     * @param date LocalDate 对象
     * @return 格式化后的字符串
     */
    public static String formatDefault(LocalDate date) {
        return format(date, YYYY_MM_DD);
    }

    /**
     * 解析字符串为 LocalDate
     *
     * @param dateStr   日期字符串
     * @param formatter 格式化器
     * @return LocalDate 对象
     * @throws DateTimeParseException 如果解析失败
     */
    public static LocalDate parseToLocalDate(String dateStr,
                                             DateTimeFormatter formatter) {
        return dateStr != null ? LocalDate.parse(dateStr, formatter) : null;
    }

    /**
     * 安全解析字符串为 LocalDate
     *
     * @param dateStr   日期字符串
     * @param formatter 格式化器
     * @return LocalDate 对象，解析失败返回null
     */
    public static LocalDate safeParseToLocalDate(String dateStr,
                                                 DateTimeFormatter formatter) {
        try {
            return parseToLocalDate(dateStr, formatter);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // ==================== LocalTime 相关方法 ====================

    /**
     * 格式化 LocalTime 为字符串
     *
     * @param time      LocalTime 对象
     * @param formatter 格式化器
     * @return 格式化后的字符串
     */
    public static String format(LocalTime time,
                                DateTimeFormatter formatter) {
        return time != null ? time.format(formatter) : null;
    }

    /**
     * 格式化 LocalTime 为默认格式 (HH:mm:ss)
     *
     * @param time LocalTime 对象
     * @return 格式化后的字符串
     */
    public static String formatDefault(LocalTime time) {
        return format(time, HH_MM_SS);
    }

    /**
     * 解析字符串为 LocalTime
     *
     * @param timeStr   时间字符串
     * @param formatter 格式化器
     * @return LocalTime 对象
     * @throws DateTimeParseException 如果解析失败
     */
    public static LocalTime parseToLocalTime(String timeStr,
                                             DateTimeFormatter formatter) {
        return timeStr != null ? LocalTime.parse(timeStr, formatter) : null;
    }

    /**
     * 安全解析字符串为 LocalTime
     *
     * @param timeStr   时间字符串
     * @param formatter 格式化器
     * @return LocalTime 对象，解析失败返回null
     */
    public static LocalTime safeParseToLocalTime(String timeStr,
                                                 DateTimeFormatter formatter) {
        try {
            return parseToLocalTime(timeStr, formatter);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // ==================== 与 java.util.Date 的转换 ====================

    /**
     * 将 Date 转换为 LocalDateTime
     *
     * @param date Date 对象
     * @return LocalDateTime 对象
     */
    public static LocalDateTime toLocalDateTime(Date date) {
        return date != null ? date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime() : null;
    }

    /**
     * 将 Date 转换为 LocalDate
     *
     * @param date Date 对象
     * @return LocalDate 对象
     */
    public static LocalDate toLocalDate(Date date) {
        return date != null ? date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate() : null;
    }

    /**
     * 将 LocalDateTime 转换为 Date
     *
     * @param dateTime LocalDateTime 对象
     * @return Date 对象
     */
    public static Date toDate(LocalDateTime dateTime) {
        return dateTime != null ? Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant()) : null;
    }

    /**
     * 将 LocalDate 转换为 Date
     *
     * @param date LocalDate 对象
     * @return Date 对象
     */
    public static Date toDate(LocalDate date) {
        return date != null ? Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()) : null;
    }

    // ==================== 时间戳相关方法 ====================

    /**
     * 将时间戳转换为 LocalDateTime
     *
     * @param timestamp 时间戳（毫秒）
     * @return LocalDateTime 对象
     */
    public static LocalDateTime toLocalDateTime(long timestamp) {
        return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    /**
     * 将 LocalDateTime 转换为时间戳
     *
     * @param dateTime LocalDateTime 对象
     * @return 时间戳（毫秒）
     */
    public static long toTimestamp(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() : 0;
    }

    // ==================== 智能解析方法 ====================

    /**
     * 智能解析日期时间字符串
     * 支持多种常见格式
     *
     * @param dateTimeStr 日期时间字符串
     * @return LocalDateTime 对象，解析失败返回null
     */
    public static LocalDateTime smartParse(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.trim().isEmpty()) {
            return null;
        }

        String str = dateTimeStr.trim();
        DateTimeFormatter[] formatters = {
                YYYY_MM_DD_HH_MM_SS,
                YYYY_MM_DD_HH_MM,
                YYYY_MM_DD,
                YYYYMMDDHHMMSS,
                YYYYMMDD,
                ISO_DATE_TIME,
                ISO_DATE
        };

        for (DateTimeFormatter formatter : formatters) {
            try {
                if (formatter == YYYY_MM_DD || formatter == YYYYMMDD || formatter == ISO_DATE) {
                    LocalDate date = LocalDate.parse(str, formatter);
                    return date.atStartOfDay();
                } else {
                    return LocalDateTime.parse(str, formatter);
                }
            } catch (DateTimeParseException e) {
                // 继续尝试下一个格式化器
            }
        }
        return null;
    }

    // ==================== 工具方法 ====================

    /**
     * 获取当前时间的格式化字符串
     *
     * @param formatter 格式化器
     * @return 当前时间的格式化字符串
     */
    public static String now(DateTimeFormatter formatter) {
        return LocalDateTime.now().format(formatter);
    }

    /**
     * 获取当前时间的默认格式字符串
     *
     * @return 当前时间的格式化字符串 (yyyy-MM-dd HH:mm:ss)
     */
    public static String now() {
        return now(getDefaultDateTimeFormatter());
    }

    /**
     * 获取当前日期的格式化字符串
     *
     * @param formatter 格式化器
     * @return 当前日期的格式化字符串
     */
    public static String today(DateTimeFormatter formatter) {
        return LocalDate.now().format(formatter);
    }

    /**
     * 获取当前日期的默认格式字符串
     *
     * @return 当前日期的格式化字符串 (yyyy-MM-dd)
     */
    public static String today() {
        return today(YYYY_MM_DD);
    }

    /**
     * 创建自定义格式化器
     *
     * @param pattern 格式模式
     * @return DateTimeFormatter 对象
     */
    public static DateTimeFormatter ofPattern(String pattern) {
        return DateTimeFormatter.ofPattern(pattern);
    }
}
