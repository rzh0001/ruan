package com.ruanzh.web.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import tools.jackson.databind.ext.javatime.deser.LocalDateDeserializer;
import tools.jackson.databind.ext.javatime.deser.LocalDateTimeDeserializer;
import tools.jackson.databind.ext.javatime.deser.LocalTimeDeserializer;
import tools.jackson.databind.ext.javatime.ser.LocalDateSerializer;
import tools.jackson.databind.ext.javatime.ser.LocalDateTimeSerializer;
import tools.jackson.databind.ext.javatime.ser.LocalTimeSerializer;
import tools.jackson.databind.module.SimpleModule;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Locale;
import java.util.TimeZone;

import static com.ruanzh.util.DateTimeFormatterUtil.*;

/**
 * JacksonConfig
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class JacksonConfig {

    @Bean
    @Primary
    public JsonMapperBuilderCustomizer jsonCustomizer() {
        return builder -> {
            // 自定义日期时间格式模块
            SimpleModule javaTimeModule = new SimpleModule();
            javaTimeModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(getDefaultDateTimeFormatter()));
            javaTimeModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(getDefaultDateTimeFormatter()));
            javaTimeModule.addSerializer(LocalDate.class, new LocalDateSerializer(getDefaultDateFormatter()));
            javaTimeModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(getDefaultDateFormatter()));
            javaTimeModule.addSerializer(LocalTime.class, new LocalTimeSerializer(getDefaultTimeFormatter()));
            javaTimeModule.addDeserializer(LocalTime.class, new LocalTimeDeserializer(getDefaultTimeFormatter()));

            builder.addModule(javaTimeModule)
                   .defaultLocale(Locale.CHINA)
                   .defaultTimeZone(TimeZone.getTimeZone(ZoneId.of("Asia/Shanghai")));
        };
    }

}
