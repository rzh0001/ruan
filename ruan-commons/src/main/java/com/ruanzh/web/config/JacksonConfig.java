package com.ruanzh.web.config;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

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
    public Jackson2ObjectMapperBuilderCustomizer jsonCustomizer() {
        return builder -> {

            // 指定格式
            JavaTimeModule javaTimeModule = new JavaTimeModule();
            javaTimeModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(getDefaultDateTimeFormatter()));
            javaTimeModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(getDefaultDateTimeFormatter()));

            javaTimeModule.addSerializer(LocalDate.class, new LocalDateSerializer(getDefaultDateFormatter()));
            javaTimeModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(getDefaultDateFormatter()));

            javaTimeModule.addSerializer(LocalTime.class, new LocalTimeSerializer(getDefaultTimeFormatter()));
            javaTimeModule.addDeserializer(LocalTime.class, new LocalTimeDeserializer(getDefaultTimeFormatter()));

            builder.modules(javaTimeModule)
                   .locale(Locale.CHINA)
                   .timeZone(TimeZone.getTimeZone(ZoneId.of("Asia/Shanghai")))
                   .simpleDateFormat(PATTERN_YYYY_MM_DD_HH_MM_SS)
                   .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            ;

        };
    }

}
