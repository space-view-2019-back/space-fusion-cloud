package com.sf.form.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.dto.FormControlConfigDTO;
import com.sf.form.service.IDynamicDataService;
import com.sf.form.service.IDynamicFormMetadataService;
import com.sf.form.service.ITableLinkageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 表格联动服务实现
 * 处理表格控件的数据联动和验证逻辑
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TableLinkageServiceImpl implements ITableLinkageService {

    private final ObjectMapper objectMapper;

    @Autowired
    @Lazy
    private IDynamicDataService dynamicDataService;

    @Autowired
    private IDynamicFormMetadataService formMetadataService;

    @Override
    public List<Map<String, Object>> processTableLinkage(FormControlConfigDTO.TableConfigDTO tableConfig,
                                                          List<Map<String, Object>> tableData) {
        if (tableConfig == null || !Boolean.TRUE.equals(tableConfig.getEnableLinkage()) ||
            CollectionUtils.isEmpty(tableConfig.getLinkageConfigs()) || CollectionUtils.isEmpty(tableData)) {
            return tableData;
        }

        log.debug("开始处理表格联动逻辑，数据行数: {}, 联动配置数: {}", 
                  tableData.size(), tableConfig.getLinkageConfigs().size());

        List<Map<String, Object>> processedData = new ArrayList<>();
        
        for (Map<String, Object> rowData : tableData) {
            Map<String, Object> processedRow = new HashMap<>(rowData);
            
            // 处理每个联动配置
            for (FormControlConfigDTO.TableLinkageConfigDTO linkageConfig : tableConfig.getLinkageConfigs()) {
                processRowLinkage(processedRow, linkageConfig, tableConfig);
            }
            
            processedData.add(processedRow);
        }

        return processedData;
    }

    @Override
    public ValidationResult validateTableData(FormControlConfigDTO.TableConfigDTO tableConfig,
                                              List<Map<String, Object>> tableData) {
        if (tableConfig == null) {
            return new ValidationResult(false, "表格配置不能为空");
        }

        if (CollectionUtils.isEmpty(tableData)) {
            // 检查最小行数
            if (tableConfig.getMinRows() != null && tableConfig.getMinRows() > 0) {
                return new ValidationResult(false, 
                    String.format("表格数据不能为空，最少需要%d行数据", tableConfig.getMinRows()));
            }
            return new ValidationResult(true, "验证通过");
        }

        Map<String, String> fieldErrors = new HashMap<>();
        
        // 验证行数限制
        if (tableConfig.getMaxRows() != null && tableData.size() > tableConfig.getMaxRows()) {
            return new ValidationResult(false, 
                String.format("表格数据超过最大行数限制，最多允许%d行", tableConfig.getMaxRows()));
        }
        
        if (tableConfig.getMinRows() != null && tableData.size() < tableConfig.getMinRows()) {
            return new ValidationResult(false, 
                String.format("表格数据少于最小行数要求，最少需要%d行", tableConfig.getMinRows()));
        }

        // 验证每行数据
        for (int i = 0; i < tableData.size(); i++) {
            Map<String, Object> rowData = tableData.get(i);
            validateRowData(rowData, tableConfig.getColumns(), fieldErrors, i + 1);
        }

        if (!fieldErrors.isEmpty()) {
            return new ValidationResult(false, "表格数据验证失败", fieldErrors);
        }

        return new ValidationResult(true, "验证通过");
    }

    @Override
    public List<FormControlConfigDTO.OptionDTO> processLinkageTrigger(
            FormControlConfigDTO.TableLinkageConfigDTO linkageConfig,
            Object sourceValue,
            List<FormControlConfigDTO.OptionDTO> targetOptions) {
        
        if (linkageConfig == null || sourceValue == null || CollectionUtils.isEmpty(targetOptions)) {
            return targetOptions;
        }

        String linkageType = linkageConfig.getLinkageType();
        Map<String, Object> linkageRules = linkageConfig.getLinkageRules();

        switch (linkageType) {
            case "option_filter":
                return filterOptionsByValue(sourceValue, targetOptions, linkageRules);
            case "value_change":
                return processValueChangeLinkage(sourceValue, targetOptions, linkageRules);
            default:
                log.warn("未支持的联动类型: {}", linkageType);
                return targetOptions;
        }
    }

    @Override
    public List<Map<String, Object>> getSubTableTableData(Long formId, Long mainRecordId,
                                                           String subTableName, String tableFieldName) {
        try {
            // 通过动态数据服务查询子表数据
            // 这里需要根据实际的数据结构来实现
            log.debug("获取子表表格数据: formId={}, mainRecordId={}, subTableName={}, tableFieldName={}", 
                      formId, mainRecordId, subTableName, tableFieldName);
            
            // TODO: 实现具体的子表表格数据查询逻辑
            // 可以通过dynamicDataService查询子表数据，然后提取表格字段的JSON数据
            return new ArrayList<>();
            
        } catch (Exception e) {
            log.error("获取子表表格数据失败", e);
            throw new InvalidParamException("获取子表表格数据失败: " + e.getMessage());
        }
    }

    @Override
    public void saveSubTableTableData(Long formId, Long mainRecordId, String subTableName,
                                      String tableFieldName, List<Map<String, Object>> tableData) {
        try {
            log.debug("保存子表表格数据: formId={}, mainRecordId={}, subTableName={}, tableFieldName={}", 
                      formId, mainRecordId, subTableName, tableFieldName);
            
            // TODO: 实现具体的子表表格数据保存逻辑
            // 将表格数据转换为JSON字符串，保存到子表的对应字段中
            
        } catch (Exception e) {
            log.error("保存子表表格数据失败", e);
            throw new InvalidParamException("保存子表表格数据失败: " + e.getMessage());
        }
    }

    /**
     * 处理行联动逻辑
     */
    private void processRowLinkage(Map<String, Object> rowData,
                                   FormControlConfigDTO.TableLinkageConfigDTO linkageConfig,
                                   FormControlConfigDTO.TableConfigDTO tableConfig) {
        
        String sourceColumn = linkageConfig.getSourceColumn();
        String targetColumn = linkageConfig.getTargetColumn();
        
        if (!StringUtils.hasText(sourceColumn) || !StringUtils.hasText(targetColumn)) {
            return;
        }

        Object sourceValue = rowData.get(sourceColumn);
        if (sourceValue == null) {
            return;
        }

        // 找到目标列的配置
        FormControlConfigDTO.TableColumnConfigDTO targetColumnConfig = tableConfig.getColumns().stream()
                .filter(col -> targetColumn.equals(col.getColumnName()))
                .findFirst()
                .orElse(null);

        if (targetColumnConfig == null || CollectionUtils.isEmpty(targetColumnConfig.getOptions())) {
            return;
        }

        // 处理联动
        List<FormControlConfigDTO.OptionDTO> filteredOptions = processLinkageTrigger(
                linkageConfig, sourceValue, targetColumnConfig.getOptions());

        // 更新行数据中的可选项（如果需要的话）
        // 这里可能需要根据具体业务需求来决定如何处理联动结果
        log.debug("列 {} 的值 {} 触发联动，目标列 {} 的选项从 {} 个变为 {} 个",
                  sourceColumn, sourceValue, targetColumn, 
                  targetColumnConfig.getOptions().size(), filteredOptions.size());
    }

    /**
     * 验证行数据
     */
    private void validateRowData(Map<String, Object> rowData, 
                                 List<FormControlConfigDTO.TableColumnConfigDTO> columns,
                                 Map<String, String> fieldErrors, int rowIndex) {
        
        for (FormControlConfigDTO.TableColumnConfigDTO column : columns) {
            String columnName = column.getColumnName();
            Object value = rowData.get(columnName);
            
            // 验证必填字段
            if (Boolean.TRUE.equals(column.getRequired()) && isEmpty(value)) {
                fieldErrors.put(String.format("row_%d_%s", rowIndex, columnName), 
                               String.format("第%d行的【%s】不能为空", rowIndex, column.getColumnLabel()));
                continue;
            }
            
            // 验证字段类型
            if (value != null) {
                validateColumnValue(value, column, fieldErrors, rowIndex);
            }
        }
    }

    /**
     * 验证列值
     */
    private void validateColumnValue(Object value, FormControlConfigDTO.TableColumnConfigDTO column,
                                     Map<String, String> fieldErrors, int rowIndex) {
        
        String columnType = column.getColumnType();
        String columnName = column.getColumnName();
        
        try {
            switch (columnType.toLowerCase()) {
                case "number":
                    if (!(value instanceof Number)) {
                        Double.parseDouble(value.toString());
                    }
                    break;
                case "date":
                    // 日期格式验证
                    if (!(value instanceof Date) && !StringUtils.hasText(value.toString())) {
                        throw new IllegalArgumentException("日期格式不正确");
                    }
                    break;
                case "select":
                    // 验证是否在选项列表中
                    if (!CollectionUtils.isEmpty(column.getOptions())) {
                        boolean validOption = column.getOptions().stream()
                                .anyMatch(option -> Objects.equals(option.getValue(), value.toString()));
                        if (!validOption) {
                            throw new IllegalArgumentException("不在有效选项列表中");
                        }
                    }
                    break;
            }
        } catch (Exception e) {
            fieldErrors.put(String.format("row_%d_%s", rowIndex, columnName),
                           String.format("第%d行的【%s】格式不正确: %s", rowIndex, column.getColumnLabel(), e.getMessage()));
        }
    }

    /**
     * 根据值过滤选项
     */
    private List<FormControlConfigDTO.OptionDTO> filterOptionsByValue(Object sourceValue,
                                                                      List<FormControlConfigDTO.OptionDTO> targetOptions,
                                                                      Map<String, Object> linkageRules) {
        
        if (linkageRules == null || linkageRules.isEmpty()) {
            return targetOptions;
        }

        // 获取过滤规则
        Object filterRule = linkageRules.get("filterRule");
        if (!(filterRule instanceof Map)) {
            return targetOptions;
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> filterMap = (Map<String, Object>) filterRule;
        
        // 根据源值查找对应的目标值列表
        Object targetValues = filterMap.get(sourceValue.toString());
        if (targetValues == null) {
            return Collections.emptyList();
        }

        if (targetValues instanceof List) {
            @SuppressWarnings("unchecked")
            List<String> validValues = (List<String>) targetValues;
            return targetOptions.stream()
                    .filter(option -> validValues.contains(option.getValue()))
                    .collect(Collectors.toList());
        }

        return targetOptions;
    }

    /**
     * 处理值变更联动
     */
    private List<FormControlConfigDTO.OptionDTO> processValueChangeLinkage(Object sourceValue,
                                                                            List<FormControlConfigDTO.OptionDTO> targetOptions,
                                                                            Map<String, Object> linkageRules) {
        
        // 可以根据业务需求实现具体的值变更联动逻辑
        log.debug("处理值变更联动: sourceValue={}", sourceValue);
        return targetOptions;
    }

    /**
     * 判断值是否为空
     */
    private boolean isEmpty(Object value) {
        if (value == null) {
            return true;
        }
        if (value instanceof String) {
            return !StringUtils.hasText((String) value);
        }
        if (value instanceof Collection) {
            return ((Collection<?>) value).isEmpty();
        }
        return false;
    }
} 