package com.ht.cloud.annotation;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;


public class JsonFormatValidator implements ConstraintValidator<ValidJson, String> {

    private Class<?> targetType;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void initialize(ValidJson constraintAnnotation) {
        this.targetType = constraintAnnotation.targetType();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isEmpty()) {
            return true; // 结合@NotBlank使用
        }

        try {
            // 使用标准Jackson API解析
            JsonNode parsed = objectMapper.readTree(value);

            // 类型兼容性检查
            if (targetType != Object.class) {
                // 如果是集合类型校验
                if (targetType == List.class && !parsed.isArray()) {
                    return false;
                }
                // 其他类型转换尝试
                objectMapper.readValue(value, targetType);
            }
            return true;
        } catch (JsonProcessingException e) {
            return false;
        }
    }
}
