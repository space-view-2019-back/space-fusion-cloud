package com.sf.core.config.json;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.deser.ContextualDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import com.sf.core.exception.InvalidParamException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import java.io.IOException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.TimeZone;

/**
 * @program: sat_manager
 * @description:
 * @author: JiachengLai
 * @create: 2020-08-25
 **/
@Configuration
public class BaseJacksonConfig {
    /**
     * 公用的日期时间格式化器
     */
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(DatePattern.NORM_DATETIME_PATTERN);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DatePattern.NORM_DATE_PATTERN);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern(DatePattern.NORM_TIME_PATTERN);
    private static final ThreadLocal<SimpleDateFormat> NORM_DATETIME_FORMATTER = ThreadLocal.withInitial(() -> new SimpleDateFormat(DatePattern.NORM_DATETIME_PATTERN));

    public static ObjectMapper createObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        // 指定时区
        objectMapper.setTimeZone(TimeZone.getTimeZone("GMT+8:00"));
        // 日期类型字符串处理
        objectMapper.setDateFormat(new SimpleDateFormat(DatePattern.NORM_DATETIME_PATTERN));

        // Java8日期日期处理
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DateTimeFormatter.ofPattern(DatePattern.NORM_DATETIME_PATTERN)));
        javaTimeModule.addSerializer(LocalDate.class, new LocalDateSerializer(DateTimeFormatter.ofPattern(DatePattern.NORM_DATE_PATTERN)));
        javaTimeModule.addSerializer(LocalTime.class, new LocalTimeSerializer(DateTimeFormatter.ofPattern(DatePattern.NORM_TIME_PATTERN)));
        javaTimeModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(DateTimeFormatter.ofPattern(DatePattern.NORM_DATETIME_PATTERN)));
        javaTimeModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(DateTimeFormatter.ofPattern(DatePattern.NORM_DATE_PATTERN)));
        javaTimeModule.addDeserializer(LocalTime.class, new LocalTimeDeserializer(DateTimeFormatter.ofPattern(DatePattern.NORM_TIME_PATTERN)));
        objectMapper.registerModule(javaTimeModule);

        /* 其他类型处理 */
        SimpleModule simpleModule = new SimpleModule();
        // 在序列化时将Long转为字符串以便将数据传给前端时保留精度
        simpleModule.addSerializer(Long.class, ToStringSerializer.instance);
        simpleModule.addSerializer(Timestamp.class, new CustomTimestampSerializer());
        simpleModule.addDeserializer(Timestamp.class, new CustomTimestampDeserializer());
        objectMapper.registerModule(simpleModule);

        /* 序列化时忽略null值 */
        objectMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);

        /* 反序列化时忽略不存在的属性 */
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return objectMapper;
    }

    /**
     * 1. 适配JSON方式传参
     * 类型POST，Content-Type 是application/json 方式的请求
     * 对于这类请求，controller中需要加上@RequestBody注解来标注到我们用来接收请求参数的局部变量上
     * 2. 也能格式化后端发送到前端的JSON数据
     * 可解决 LocalDateTime类型数据传到前端时会带T问题 与 雪花算法id传到前端精度丢失问题
     */
    @Bean
    public MappingJackson2HttpMessageConverter mappingJackson2HttpMessageConverter() {
        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter();
        converter.setObjectMapper(createObjectMapper());
        return converter;
    }

    /**
     * 以下定义的converter将GET请求及POST表单方式传参转换为Date/LocalData/LocalDateTime
     */
    @Bean
    public Converter<String, Date> dateConverter() {
        return new Converter<String, Date>() {
            @Override
            public Date convert(String source) {
                SimpleDateFormat formatter = new SimpleDateFormat(DatePattern.NORM_DATETIME_PATTERN);
                try {
                    return formatter.parse(source);
                } catch (Exception e) {
                   throw new InvalidParamException(String.format("Error parsing %s to Date", source));
                }
            }
        };
    }

    @Bean
    public Converter<String, LocalTime> localTimeConverter() {
        return new Converter<String, LocalTime>() {
            @Override
            public LocalTime convert(String source) {
                return LocalTime.parse(source, TIME_FORMATTER);
            }
        };
    }

    @Bean
    public Converter<String, LocalDate> localDateConverter() {
        return new Converter<String, LocalDate>() {
            @Override
            public LocalDate convert(String source) {
                return LocalDate.parse(source, DATE_FORMATTER);
            }
        };
    }

    @Bean
    public Converter<String, LocalDateTime> localDateTimeConverter() {
        return new Converter<String, LocalDateTime>() {
            @Override
            public LocalDateTime convert(String source) {
                return LocalDateTime.parse(source, DATE_TIME_FORMATTER);
            }
        };
    }

    /**
     * 自定义的Timestamp序列化器，支持@JsonFormat注解。
     */
    public static class CustomTimestampSerializer extends StdSerializer<Timestamp> implements ContextualSerializer {
        private String pattern;

        /**
         * 默认构造函数
         */
        public CustomTimestampSerializer() {
            this(null, null);
        }

        /**
         * 带参数的构造函数
         *
         * @param t       类型信息
         * @param pattern 时间格式
         */
        public CustomTimestampSerializer(Class<Timestamp> t, String pattern) {
            super(t);
            this.pattern = pattern;
        }

        /**
         * 创建上下文相关的序列化器实例
         *
         * @param prov     序列化提供者
         * @param property 属性信息
         * @return 返回上下文相关的序列化器
         * @throws JsonMappingException JSON映射异常
         */
        @Override
        public JsonSerializer<?> createContextual(SerializerProvider prov, BeanProperty property) throws JsonMappingException {
            JsonFormat.Value format = null;
            if (property != null) {
                format = property.findPropertyFormat(prov.getConfig(), property.getType().getRawClass());
            }
            String pattern = (format != null) ? format.getPattern() : null;
            return new CustomTimestampSerializer(Timestamp.class, pattern);
        }

        /**
         * 执行实际的序列化操作
         *
         * @param value    需要序列化的时间戳
         * @param gen      JSON生成器
         * @param provider 序列化提供者
         * @throws IOException IO异常
         */
        @Override
        public void serialize(Timestamp value, JsonGenerator gen, SerializerProvider provider) throws IOException {
            SimpleDateFormat sdf = (pattern != null && !pattern.isEmpty() && !pattern.equals(DatePattern.NORM_DATETIME_PATTERN)) ? new SimpleDateFormat(pattern) : NORM_DATETIME_FORMATTER.get();
            gen.writeString(sdf.format(value));
        }
    }

    /**
     * 自定义的Timestamp反序列化器，支持@JsonFormat注解。
     */
    public static class CustomTimestampDeserializer extends JsonDeserializer<Timestamp> implements ContextualDeserializer {

        private String pattern;

        /**
         * 默认构造函数
         */
        public CustomTimestampDeserializer() {
            this(null);
        }

        /**
         * 带参数的构造函数
         *
         * @param pattern 时间格式
         */
        public CustomTimestampDeserializer(String pattern) {
            this.pattern = pattern;
        }

        /**
         * 创建上下文相关的反序列化器实例
         *
         * @param ctxt     反序列化上下文
         * @param property 属性信息
         * @return 返回上下文相关的反序列化器
         * @throws JsonMappingException JSON映射异常
         */
        @Override
        public JsonDeserializer<?> createContextual(DeserializationContext ctxt, BeanProperty property) throws JsonMappingException {
            JsonFormat.Value format = null;
            if (property != null) {
                format = property.findPropertyFormat(ctxt.getConfig(), property.getType().getRawClass());
            }
            String pattern = (format != null) ? format.getPattern() : null;
            return new CustomTimestampDeserializer(pattern);
        }

        /**
         * 执行实际的反序列化操作
         *
         * @param p    JSON解析器
         * @param ctxt 反序列化上下文
         * @return 返回反序列化后的时间戳对象
         * @throws IOException IO异常
         */
        @Override
        public Timestamp deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            SimpleDateFormat sdf;
            try {
                // 如果pattern不为空并且与默认的格式不同，使用自定义格式进行反序列化
                sdf = (pattern != null && !pattern.isEmpty() && !pattern.equals(DatePattern.NORM_DATETIME_PATTERN)) ? new SimpleDateFormat(pattern) : NORM_DATETIME_FORMATTER.get();
                return new Timestamp(sdf.parse(p.getValueAsString()).getTime());
            } catch (Exception e) {
                throw new IOException("解析Timestamp出错", e);
            }
        }
    }
}