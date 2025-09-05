package com.sf.form.service;

import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.dto.FormControlConfigDTO;

import java.util.List;
import java.util.Map;

/**
 * 数据验证服务接口
 * 处理动态表单数据的完整验证逻辑
 *
 * @author CodeWave
 * @since 2024-01-01
 */
public interface IDataValidationService {

    /**
     * 验证动态表单数据
     * 
     * @param formConfig 表单配置
     * @param insertDTO 插入数据DTO
     * @return 验证结果
     */
    ValidationResult validateFormData(DynamicFormConfigDTO formConfig, DynamicDataInsertDTO insertDTO);

    /**
     * 验证动态表单数据
     * 
     * @param formConfig 表单配置
     * @param insertDTO 插入数据DTO
     * @param skipLinkageValidation 是否跳过联动验证（前端已处理联动时为true）
     * @return 验证结果
     */
    ValidationResult validateFormData(DynamicFormConfigDTO formConfig, DynamicDataInsertDTO insertDTO, boolean skipLinkageValidation);

    /**
     * 验证主表数据
     * 
     * @param formConfig 表单配置
     * @param mainData 主表数据
     * @return 验证结果
     */
    ValidationResult validateMainTableData(DynamicFormConfigDTO formConfig, Map<String, Object> mainData);

    /**
     * 验证子表数据
     * 
     * @param formConfig 表单配置
     * @param subTableName 子表名称
     * @param subDataList 子表数据列表
     * @return 验证结果
     */
    ValidationResult validateSubTableData(DynamicFormConfigDTO formConfig, String subTableName, 
                                          List<Map<String, Object>> subDataList);

    /**
     * 验证单个字段值
     * 
     * @param controlConfig 控件配置
     * @param fieldValue 字段值
     * @param fieldName 字段名称（用于错误提示）
     * @return 验证结果
     */
    FieldValidationResult validateFieldValue(FormControlConfigDTO controlConfig, Object fieldValue, String fieldName);

    /**
     * 验证单个字段值
     * 
     * @param controlConfig 控件配置
     * @param fieldValue 字段值
     * @param fieldName 字段名称（用于错误提示）
     * @param skipLinkageValidation 是否跳过联动验证（表格字段的联动验证）
     * @return 验证结果
     */
    FieldValidationResult validateFieldValue(FormControlConfigDTO controlConfig, Object fieldValue, String fieldName, boolean skipLinkageValidation);

    /**
     * 验证文件类型字段
     * 
     * @param controlConfig 控件配置
     * @param fileUrls 文件URL列表
     * @return 验证结果
     */
    ValidationResult validateFileField(FormControlConfigDTO controlConfig, List<String> fileUrls);

    /**
     * 验证多选字段（部门多选、联系人多选等）
     * 
     * @param controlConfig 控件配置
     * @param selectedIds 选中的ID列表
     * @return 验证结果
     */
    ValidationResult validateMultiSelectField(FormControlConfigDTO controlConfig, List<Long> selectedIds);

    /**
     * 验证数字精度
     * 
     * @param numberConfig 数字配置
     * @param value 数值
     * @return 验证结果
     */
    ValidationResult validateNumberPrecision(FormControlConfigDTO.NumberConfigDTO numberConfig, Object value);

    /**
     * 验证结果类
     */
    class ValidationResult {
        private boolean valid;
        private String message;
        private Map<String, String> fieldErrors;

        public ValidationResult(boolean valid, String message) {
            this.valid = valid;
            this.message = message;
        }

        public ValidationResult(boolean valid, String message, Map<String, String> fieldErrors) {
            this.valid = valid;
            this.message = message;
            this.fieldErrors = fieldErrors;
        }

        // Getters and Setters
        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public Map<String, String> getFieldErrors() { return fieldErrors; }
        public void setFieldErrors(Map<String, String> fieldErrors) { this.fieldErrors = fieldErrors; }
    }

    /**
     * 字段验证结果类
     */
    class FieldValidationResult {
        private boolean valid;
        private String message;
        private Object convertedValue; // 转换后的值（如类型转换）

        public FieldValidationResult(boolean valid, String message) {
            this.valid = valid;
            this.message = message;
        }

        public FieldValidationResult(boolean valid, String message, Object convertedValue) {
            this.valid = valid;
            this.message = message;
            this.convertedValue = convertedValue;
        }

        // Getters and Setters
        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public Object getConvertedValue() { return convertedValue; }
        public void setConvertedValue(Object convertedValue) { this.convertedValue = convertedValue; }
    }
} 