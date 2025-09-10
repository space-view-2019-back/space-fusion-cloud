package com.sf.form.service;

import com.sf.form.model.dto.FormControlConfigDTO;

import java.util.List;
import java.util.Map;

/**
 * 表格联动服务接口
 * 处理表格控件的数据联动和验证逻辑
 *
 * @author CodeWave
 * @since 2024-01-01
 */
public interface ITableLinkageService {

    /**
     * 处理表格数据联动
     * 
     * @param tableConfig 表格配置
     * @param tableData 表格数据
     * @return 处理后的表格数据
     */
    List<Map<String, Object>> processTableLinkage(FormControlConfigDTO.TableConfigDTO tableConfig, 
                                                   List<Map<String, Object>> tableData);

    /**
     * 验证表格数据
     * 
     * @param tableConfig 表格配置
     * @param tableData 表格数据
     * @return 验证结果
     */
    ValidationResult validateTableData(FormControlConfigDTO.TableConfigDTO tableConfig, 
                                       List<Map<String, Object>> tableData);

    /**
     * 处理联动触发
     * 
     * @param linkageConfig 联动配置
     * @param sourceValue 源值
     * @param targetOptions 目标选项
     * @return 联动后的目标选项
     */
    List<FormControlConfigDTO.OptionDTO> processLinkageTrigger(
            FormControlConfigDTO.TableLinkageConfigDTO linkageConfig,
            Object sourceValue,
            List<FormControlConfigDTO.OptionDTO> targetOptions);

    /**
     * 获取子表中表格字段的数据
     * 
     * @param formId 表单ID
     * @param mainRecordId 主记录ID
     * @param subTableName 子表名
     * @param tableFieldName 表格字段名
     * @return 表格数据
     */
    List<Map<String, Object>> getSubTableTableData(Long formId, Long mainRecordId, 
                                                    String subTableName, String tableFieldName);

    /**
     * 保存子表中表格字段的数据
     * 
     * @param formId 表单ID
     * @param mainRecordId 主记录ID
     * @param subTableName 子表名
     * @param tableFieldName 表格字段名
     * @param tableData 表格数据
     */
    void saveSubTableTableData(Long formId, Long mainRecordId, String subTableName, 
                               String tableFieldName, List<Map<String, Object>> tableData);

    /**
     * 验证结果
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
} 