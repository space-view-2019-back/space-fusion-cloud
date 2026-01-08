package com.sf.api.config;


import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.method.HandlerMethod;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

@AutoConfiguration
public class OpenApiAutoConfiguration {

    @Value("${spring.application.name}")
    private String serviceName;

    @Bean
    public OpenAPI baseOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title(serviceName + " API Documentation")
                        .version("1.0.0"))
                .servers(List.of(
                        new Server().url("/" + serviceName)  // 自动以服务名为前缀
                ));
    }

    @Bean
    public OperationCustomizer operationIdCustomizer() {
        return (Operation operation, HandlerMethod handlerMethod) -> {
            // 获取类名 (e.g., UserController)
            String controllerName = handlerMethod.getBeanType().getSimpleName();
            // 获取方法名 (e.g., save)
            String methodName = handlerMethod.getMethod().getName();
            // 拼接成全局唯一的 ID (e.g., UserController_save)
            operation.setOperationId(controllerName + "_" + methodName);
            return operation;
        };
    }

    /**
     * 自定义转换器：让 Swagger 输出 x-enum-varnames 和 x-enum-descriptions
     * 这样 openapi-generator 就能生成 START = 1 这样的代码
     */
    @Bean
    public ModelConverter enumModelConverter() {
        return new ModelConverter() {
            @Override
            public Schema resolve(AnnotatedType type, ModelConverterContext context, Iterator<ModelConverter> chain) {
                // 1. 先获取基础 Schema (如果使用了 @JsonValue，这里得到的 schema 类型可能是 Integer 或 String)
                Schema<?> schema = chain.hasNext()
                        ? chain.next().resolve(type, context, chain)
                        : null;
                // 2. 解析原始 Class 类型（增强兼容性）
                Class<?> clazz = null;
                if (type.getType() instanceof Class<?>) {
                    clazz = (Class<?>) type.getType();
                } else if (type.getType() instanceof com.fasterxml.jackson.databind.JavaType) {
                    // 处理 Jackson 包装类型
                    clazz = ((com.fasterxml.jackson.databind.JavaType) type.getType()).getRawClass();
                }
                // 3. 核心判断：如果 schema 存在且原始类型是 Enum
                if (schema != null && clazz != null && clazz.isEnum()) {
                    try {
                        // 获取所有枚举常量
                        Object[] enumConstants = clazz.getEnumConstants();

                        // 生成 x-enum-varnames (START, STOP...)
                        List<String> enumNames = Arrays.stream(enumConstants)
                                .map(obj -> ((Enum<?>) obj).name())
                                .collect(Collectors.toList());
                        schema.addExtension("x-enum-varnames", enumNames);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

                return schema;
            }
        };
    }
}