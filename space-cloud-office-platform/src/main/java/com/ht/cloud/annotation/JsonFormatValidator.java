package com.ht.cloud.annotation;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;


public class JsonFormatValidator implements ConstraintValidator<ValidJson, String> {

    private Class<?> targetType;
    private int minElements;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void initialize(ValidJson constraintAnnotation) {
        this.targetType = constraintAnnotation.targetType();
        this.minElements = constraintAnnotation.minElements();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isEmpty()) {
            return true; // 结合@NotBlank使用
        }

        try {
            // 使用标准Jackson API解析
            JsonNode parsed = objectMapper.readTree(value);

            // 基础JSON结构校验
            if (!parsed.isContainerNode()) {
                return false; // 排除纯量值
            }

            // 类型兼容性校验
            if (targetType != Object.class) {
                // 集合类型特殊处理
                if (targetType == List.class) {
                    if (!parsed.isArray()) {
                        return false;
                    }
                    // 元素数量校验
                    if (parsed.size() < minElements) {
                        return false;
                    }
                } else {
                    objectMapper.readValue(value, targetType);
                }
            }
            return true;
        } catch (JsonProcessingException e) {
            return false;
        }
    }
}
