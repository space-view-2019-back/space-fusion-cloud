package com.sf.form.utils;

import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.enums.FormControlType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Set;
import java.util.HashSet;

/**
 * 字段名生成工具类
 * 为表单控件自动生成唯一的字段名称
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Slf4j
@Component
public class FieldNameGenerator {

    private static final String CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final int SUFFIX_LENGTH = 8;
    private static final SecureRandom random = new SecureRandom();

    /**
     * 根据控件类型生成唯一的字段名称
     * 格式: {ControlType}-{8位随机字符}
     * 例如: TextField-K2AD4O5B
     *
     * @param controlType 控件类型
     * @param existingFieldNames 已存在的字段名集合，用于确保唯一性
     * @return 唯一的字段名称
     */
    public String generateFieldName(FormControlType controlType, Set<String> existingFieldNames) {
        String prefix = getFieldPrefix(controlType);
        String fieldName;
        int attempts = 0;
        int maxAttempts = 100;

        do {
            String suffix = generateRandomSuffix();
            fieldName = prefix + "_" + suffix;
            attempts++;
            
            if (attempts > maxAttempts) {
                log.warn("字段名生成达到最大尝试次数，使用时间戳后缀: {}", fieldName);
                fieldName = prefix + "_" + System.currentTimeMillis() % 100000000L;
                break;
            }
        } while (existingFieldNames.contains(fieldName.toLowerCase()));

        log.debug("生成字段名: {} (尝试次数: {})", fieldName, attempts);
        return fieldName;
    }

    /**
     * 批量生成字段名，确保在整个表单内唯一
     * 
     * @param controlTypes 控件类型列表
     * @return 生成的字段名列表，按顺序对应控件类型
     */
    public java.util.List<String> generateFieldNames(java.util.List<FormControlType> controlTypes) {
        Set<String> existingNames = new HashSet<>();
        java.util.List<String> fieldNames = new java.util.ArrayList<>();
        
        for (FormControlType controlType : controlTypes) {
            String fieldName = generateFieldName(controlType, existingNames);
            existingNames.add(fieldName.toLowerCase());
            fieldNames.add(fieldName);
        }
        
        return fieldNames;
    }

    /**
     * 根据控件类型获取字段名前缀
     */
    private String getFieldPrefix(FormControlType controlType) {
        switch (controlType) {
            case SINGLE_TEXT:
                return "textfield";
            case MULTI_TEXT:
                return "textarea";
            case NUMBER:
                return "numberfield";
            case RADIO:
                return "radiobutton";
            case CHECKBOX:
                return "checkbox";
            case DATE:
                return "datefield";
            case DATE_RANGE:
                return "daterange";
            case DESCRIPTION:
                return "description";
            case PHONE:
                return "phonefield";
            case TIME_SWITCH:
                return "timeswitch";
            case RESPONSIBLE_PERSON:
                return "responsibleperson";
            case DEPARTMENT:
                return "department";
            case DEPARTMENT_MULTI:
                return "departmentmulti";
            case CONTACT_PERSON:
                return "contactperson";
            case CONTACT_PERSON_MULTI:
                return "contactpersonmulti";
            case TABLE:
                return "tablefield";
            case IMAGE:
                return "imagefield";
            case ATTACHMENT:
                return "attachmentfield";
            case CUSTOM_TABLE:
                return "customtablefield";
            case TITLE:
                return "titlefield";
            case DROPDOWN_SINGLE:
                return "dropdownsingle";
            case DROPDOWN_MULTI:
                return "dropdownmulti";
            default:
                throw new InvalidParamException("暂不支持的控件类型！");
        }
    }

    /**
     * 生成随机后缀
     */
    private String generateRandomSuffix() {
        StringBuilder suffix = new StringBuilder(SUFFIX_LENGTH);
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            suffix.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return suffix.toString();
    }

    /**
     * 验证字段名是否符合规范
     * 
     * @param fieldName 字段名
     * @return 是否符合规范
     */
    public boolean isValidFieldName(String fieldName) {
        if (fieldName == null || fieldName.trim().isEmpty()) {
            return false;
        }
        
        // 检查格式: 前缀-8位字符
        String[] parts = fieldName.split("-");
        if (parts.length != 2) {
            return false;
        }
        
        // 检查后缀长度和字符
        String suffix = parts[1];
        if (suffix.length() != SUFFIX_LENGTH) {
            return false;
        }
        
        return suffix.matches("[A-Z0-9]+");
    }
} 