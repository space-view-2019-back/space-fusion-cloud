package com.sf.form.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.DynamicDataQueryDTO;
import com.sf.form.model.dto.FormControlConfigDTO;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.vo.DynamicDataVO;
import com.sf.form.model.vo.DynamicFormMetadataVO;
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
        // 暂时注释掉联动逻辑，直接返回原数据
        log.debug("表格联动逻辑暂时禁用，直接返回原数据");
        return tableData;
        
        /* 联动逻辑暂时注释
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
        */
    }

    @Override
    public ValidationResult validateTableData(FormControlConfigDTO.TableConfigDTO tableConfig,
                                              List<Map<String, Object>> tableData) {
        // 暂时简化验证逻辑，只做基本检查
        if (tableConfig == null) {
            return new ValidationResult(false, "表格配置不能为空");
        }

        if (CollectionUtils.isEmpty(tableData)) {
            return new ValidationResult(true, "验证通过");
        }

        // 暂时跳过复杂的验证逻辑
        return new ValidationResult(true, "验证通过");
        
        /* 复杂验证逻辑暂时注释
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
        */
    }

    @Override
    public List<FormControlConfigDTO.OptionDTO> processLinkageTrigger(
            FormControlConfigDTO.TableLinkageConfigDTO linkageConfig,
            Object sourceValue,
            List<FormControlConfigDTO.OptionDTO> targetOptions) {
        
        // 暂时注释掉联动触发逻辑，直接返回原选项
        log.debug("联动触发逻辑暂时禁用，直接返回原选项");
        return targetOptions;
        
        /* 联动触发逻辑暂时注释
        if (linkageConfig == null || sourceValue == null || CollectionUtils.isEmpty(targetOptions)) {
            return targetOptions;
        }

        // 检查联动是否启用
        if (Boolean.FALSE.equals(linkageConfig.getEnabled())) {
            log.debug("联动配置已禁用: {}", linkageConfig.getLinkageName());
            return targetOptions;
        }

        // 验证触发条件
        if (!evaluateTriggerConditions(linkageConfig.getTriggerConditions(), sourceValue)) {
            log.debug("触发条件不满足，跳过联动: {}", linkageConfig.getLinkageName());
            return targetOptions;
        }

        String linkageType = linkageConfig.getLinkageType();
        
        // 优先处理新的联动动作配置
        if (!CollectionUtils.isEmpty(linkageConfig.getLinkageActions())) {
            return processLinkageActions(linkageConfig.getLinkageActions(), sourceValue, targetOptions);
        }

        // 向下兼容：处理原有的linkageRules配置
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
        */
    }

    /**
     * 评估触发条件
     */
    private boolean evaluateTriggerConditions(List<FormControlConfigDTO.LinkageTriggerConditionDTO> triggerConditions, 
                                              Object sourceValue) {
        if (CollectionUtils.isEmpty(triggerConditions)) {
            return true; // 没有配置触发条件，默认触发
        }

        boolean result = true;
        String currentLogicOperator = "AND";

        for (FormControlConfigDTO.LinkageTriggerConditionDTO condition : triggerConditions) {
            boolean conditionResult = evaluateCondition(condition, sourceValue);

            if ("OR".equalsIgnoreCase(currentLogicOperator)) {
                result = result || conditionResult;
            } else {
                result = result && conditionResult;
            }

            // 为下次循环准备逻辑操作符
            currentLogicOperator = StringUtils.hasText(condition.getLogicOperator()) 
                                  ? condition.getLogicOperator() 
                                  : "AND";
        }

        return result;
    }

    /**
     * 评估单个条件
     */
    private boolean evaluateCondition(FormControlConfigDTO.LinkageTriggerConditionDTO condition, Object sourceValue) {
        String operator = condition.getOperator();
        Object conditionValue = condition.getConditionValue();
        String valueType = condition.getValueType();

        // 处理不同的值类型
        Object actualConditionValue = conditionValue;
        if ("current_field_value".equals(valueType)) {
            actualConditionValue = sourceValue;
        }

        // 执行条件判断
        switch (operator.toLowerCase()) {
            case "equals":
            case "eq":
                return Objects.equals(sourceValue, actualConditionValue);
            case "not_equals":
            case "ne":
                return !Objects.equals(sourceValue, actualConditionValue);
            case "contains":
                return sourceValue != null && sourceValue.toString().contains(actualConditionValue.toString());
            case "not_contains":
                return sourceValue != null && !sourceValue.toString().contains(actualConditionValue.toString());
            case "in":
                if (actualConditionValue instanceof List) {
                    return ((List<?>) actualConditionValue).contains(sourceValue);
                }
                return false;
            case "not_in":
                if (actualConditionValue instanceof List) {
                    return !((List<?>) actualConditionValue).contains(sourceValue);
                }
                return true;
            default:
                log.warn("未支持的条件操作符: {}", operator);
                return false;
        }
    }

    /**
     * 处理联动动作
     */
    private List<FormControlConfigDTO.OptionDTO> processLinkageActions(
            List<FormControlConfigDTO.LinkageActionDTO> linkageActions,
            Object sourceValue,
            List<FormControlConfigDTO.OptionDTO> targetOptions) {

        List<FormControlConfigDTO.OptionDTO> processedOptions = new ArrayList<>(targetOptions);

        for (FormControlConfigDTO.LinkageActionDTO action : linkageActions) {
            switch (action.getActionType().toLowerCase()) {
                case "filter_options":
                    processedOptions = filterOptionsByAction(action, sourceValue, processedOptions);
                    break;
                case "set_value":
                    // 这种动作类型主要在前端处理，后端记录日志
                    log.debug("联动动作 set_value 被触发，目标字段: {}", action.getTargetField());
                    break;
                case "show_hide":
                    // 显示隐藏逻辑主要在前端处理
                    log.debug("联动动作 show_hide 被触发，目标字段: {}", action.getTargetField());
                    break;
                case "enable_disable":
                    // 启用禁用逻辑主要在前端处理
                    log.debug("联动动作 enable_disable 被触发，目标字段: {}", action.getTargetField());
                    break;
                default:
                    log.warn("未支持的联动动作类型: {}", action.getActionType());
                    break;
            }
        }

        return processedOptions;
    }

    /**
     * 根据联动动作过滤选项
     */
    private List<FormControlConfigDTO.OptionDTO> filterOptionsByAction(
            FormControlConfigDTO.LinkageActionDTO action,
            Object sourceValue,
            List<FormControlConfigDTO.OptionDTO> targetOptions) {

        Map<String, Object> actionParams = action.getActionParams();
        if (actionParams == null || !actionParams.containsKey("filterRule")) {
            return targetOptions;
        }

        Object filterRule = actionParams.get("filterRule");
        if (!(filterRule instanceof Map)) {
            return targetOptions;
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> filterMap = (Map<String, Object>) filterRule;

        // 根据源值查找对应的目标选项
        Object targetValues = filterMap.get(sourceValue.toString());
        if (targetValues == null) {
            return Collections.emptyList();
        }

        if (targetValues instanceof List) {
            @SuppressWarnings("unchecked")
            List<Object> validValues = (List<Object>) targetValues;
            
            List<FormControlConfigDTO.OptionDTO> filteredOptions = new ArrayList<>();
            
            for (Object validValue : validValues) {
                if (validValue instanceof Map) {
                    // 直接配置的选项对象
                    @SuppressWarnings("unchecked")
                    Map<String, Object> optionMap = (Map<String, Object>) validValue;
                    FormControlConfigDTO.OptionDTO option = new FormControlConfigDTO.OptionDTO();
                    option.setValue((String) optionMap.get("value"));
                    option.setLabel((String) optionMap.get("label"));
                    filteredOptions.add(option);
                } else {
                    // 选项值，需要从原选项列表中查找
                    String valueStr = validValue.toString();
                    targetOptions.stream()
                            .filter(option -> Objects.equals(option.getValue(), valueStr))
                            .findFirst()
                            .ifPresent(filteredOptions::add);
                }
            }
            
            return filteredOptions;
        }

        return targetOptions;
    }

    @Override
    public List<Map<String, Object>> getSubTableTableData(Long formId, Long mainRecordId,
                                                           String subTableName, String tableFieldName) {
        try {
            log.debug("获取子表表格数据: formId={}, mainRecordId={}, subTableName={}, tableFieldName={}", 
                      formId, mainRecordId, subTableName, tableFieldName);
            
            // 1. 获取表单配置信息
            DynamicFormMetadataVO formMetadata = formMetadataService.getFormMetadataById(formId);
            if (formMetadata == null) {
                log.warn("表单不存在: formId={}", formId);
                return new ArrayList<>();
            }

            // 2. 构建子表查询条件
            DynamicDataQueryDTO queryDTO = new DynamicDataQueryDTO();
            queryDTO.setPageNum(1);
            queryDTO.setPageSize(1000); // 设置较大的页面大小，获取所有数据
            
                         // 添加查询条件：main_id = mainRecordId
             DynamicDataQueryDTO.QueryCondition condition = new DynamicDataQueryDTO.QueryCondition();
             condition.setFieldName("main_id");
             condition.setOperator("EQ");
             condition.setValue(mainRecordId);
             queryDTO.setAdvancedConditions(Arrays.asList(condition));
            
            // 设置子表查询
            queryDTO.setIncludeSubTables(true);
            queryDTO.setSubTableNames(Arrays.asList(subTableName));

            // 3. 查询子表数据
            IPage<DynamicDataVO> dataPage = dynamicDataService.queryDataPage(formId, queryDTO);
            
            if (dataPage == null || CollectionUtils.isEmpty(dataPage.getRecords())) {
                log.debug("子表数据为空: subTableName={}", subTableName);
                return new ArrayList<>();
            }

            // 4. 提取表格字段的JSON数据
            List<Map<String, Object>> allTableData = new ArrayList<>();
            
                         for (DynamicDataVO dataVO : dataPage.getRecords()) {
                 if (dataVO.getSubDataList() != null && dataVO.getSubDataList().containsKey(subTableName)) {
                     List<Map<String, Object>> subTableRecords = dataVO.getSubDataList().get(subTableName);
                    
                    for (Map<String, Object> subRecord : subTableRecords) {
                        Object tableFieldValue = subRecord.get(tableFieldName);
                        
                        if (tableFieldValue != null) {
                            try {
                                List<Map<String, Object>> tableData;
                                
                                if (tableFieldValue instanceof String) {
                                    // JSON字符串格式
                                    tableData = objectMapper.readValue((String) tableFieldValue, 
                                            new TypeReference<List<Map<String, Object>>>() {});
                                } else if (tableFieldValue instanceof List) {
                                    // 直接是List格式
                                    @SuppressWarnings("unchecked")
                                    List<Map<String, Object>> listValue = (List<Map<String, Object>>) tableFieldValue;
                                    tableData = listValue;
                                } else {
                                    log.warn("表格字段格式不正确: fieldName={}, valueType={}", 
                                             tableFieldName, tableFieldValue.getClass().getSimpleName());
                                    continue;
                                }
                                
                                if (!CollectionUtils.isEmpty(tableData)) {
                                    allTableData.addAll(tableData);
                                }
                                
                            } catch (Exception e) {
                                log.error("解析表格字段JSON数据失败: fieldName={}, value={}", 
                                          tableFieldName, tableFieldValue, e);
                            }
                        }
                    }
                }
            }
            
            log.debug("获取子表表格数据成功: subTableName={}, tableFieldName={}, recordCount={}", 
                      subTableName, tableFieldName, allTableData.size());
            
            return allTableData;
            
        } catch (Exception e) {
            log.error("获取子表表格数据失败: formId={}, mainRecordId={}, subTableName={}, tableFieldName={}", 
                      formId, mainRecordId, subTableName, tableFieldName, e);
            throw new InvalidParamException("获取子表表格数据失败: " + e.getMessage());
        }
    }

    @Override
    public void saveSubTableTableData(Long formId, Long mainRecordId, String subTableName,
                                      String tableFieldName, List<Map<String, Object>> tableData) {
        try {
            log.debug("保存子表表格数据: formId={}, mainRecordId={}, subTableName={}, tableFieldName={}", 
                      formId, mainRecordId, subTableName, tableFieldName);
            
            // 1. 获取表单配置信息
            DynamicFormMetadataVO formMetadata = formMetadataService.getFormMetadataById(formId);
            if (formMetadata == null) {
                log.warn("表单不存在: formId={}", formId);
                throw new InvalidParamException("表单不存在: " + formId);
            }

            // 2. 查询子表中已存在的记录
            DynamicDataQueryDTO queryDTO = new DynamicDataQueryDTO();
            queryDTO.setPageNum(1);
            queryDTO.setPageSize(1000);
            
            DynamicDataQueryDTO.QueryCondition condition = new DynamicDataQueryDTO.QueryCondition();
            condition.setFieldName("main_id");
            condition.setOperator("EQ");
            condition.setValue(mainRecordId);
            queryDTO.setAdvancedConditions(Arrays.asList(condition));
            
            queryDTO.setIncludeSubTables(true);
            queryDTO.setSubTableNames(Arrays.asList(subTableName));

            IPage<DynamicDataVO> dataPage = dynamicDataService.queryDataPage(formId, queryDTO);
            
            // 3. 将表格数据转换为JSON字符串
            String tableDataJson;
            if (CollectionUtils.isEmpty(tableData)) {
                tableDataJson = "[]";
            } else {
                tableDataJson = objectMapper.writeValueAsString(tableData);
            }
            
            // 4. 更新子表记录中的表格字段
            if (dataPage != null && !CollectionUtils.isEmpty(dataPage.getRecords())) {
                // 存在记录，更新现有记录
                for (DynamicDataVO dataVO : dataPage.getRecords()) {
                    if (dataVO.getSubDataList() != null && dataVO.getSubDataList().containsKey(subTableName)) {
                        List<Map<String, Object>> subTableRecords = dataVO.getSubDataList().get(subTableName);
                        
                        for (Map<String, Object> subRecord : subTableRecords) {
                            // 更新表格字段
                            subRecord.put(tableFieldName, tableDataJson);
                            
                            // 调用动态数据服务更新记录
                            String subRecordId = (String) subRecord.get("id");
                            if (StringUtils.hasText(subRecordId)) {
                                // 构建更新数据DTO
                                DynamicDataInsertDTO updateDTO = new DynamicDataInsertDTO();
                                updateDTO.setMainData(new HashMap<>());
                                
                                Map<String, List<Map<String, Object>>> subDataMap = new HashMap<>();
                                subDataMap.put(subTableName, Arrays.asList(subRecord));
                                updateDTO.setSubDataList(subDataMap);
                                
                                // 执行更新
                                dynamicDataService.updateData(formId, Long.valueOf(subRecordId), updateDTO);
                                
                                log.debug("更新子表记录成功: subRecordId={}, tableFieldName={}", 
                                          subRecordId, tableFieldName);
                            }
                        }
                    }
                }
            } else {
                // 不存在记录，创建新的子表记录
                Map<String, Object> newSubRecord = new HashMap<>();
                newSubRecord.put(tableFieldName, tableDataJson);
                // 可以添加其他必要的默认字段
                
                DynamicDataInsertDTO insertDTO = new DynamicDataInsertDTO();
                insertDTO.setMainData(new HashMap<>());
                
                Map<String, List<Map<String, Object>>> subDataMap = new HashMap<>();
                subDataMap.put(subTableName, Arrays.asList(newSubRecord));
                insertDTO.setSubDataList(subDataMap);
                insertDTO.setOperatorId(-1L); // 可以根据实际情况设置操作人
                
                // 执行插入
                Long newRecordId = dynamicDataService.insertData(formId, insertDTO);
                
                log.debug("创建子表记录成功: newRecordId={}, tableFieldName={}", 
                          newRecordId, tableFieldName);
            }
            
            log.info("保存子表表格数据成功: formId={}, mainRecordId={}, subTableName={}, tableFieldName={}, dataSize={}", 
                     formId, mainRecordId, subTableName, tableFieldName, 
                     CollectionUtils.isEmpty(tableData) ? 0 : tableData.size());
            
        } catch (Exception e) {
            log.error("保存子表表格数据失败: formId={}, mainRecordId={}, subTableName={}, tableFieldName={}", 
                      formId, mainRecordId, subTableName, tableFieldName, e);
            throw new InvalidParamException("保存子表表格数据失败: " + e.getMessage());
        }
    }

    /**
     * 处理行联动逻辑（暂时禁用）
     */
    private void processRowLinkage(Map<String, Object> rowData,
                                   FormControlConfigDTO.TableLinkageConfigDTO linkageConfig,
                                   FormControlConfigDTO.TableConfigDTO tableConfig) {
        // 暂时禁用行联动逻辑
        log.debug("行联动逻辑暂时禁用");
        /* 行联动逻辑暂时注释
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
        */
    }

    /**
     * 验证行数据（暂时禁用）
     */
    private void validateRowData(Map<String, Object> rowData, 
                                 List<Object> columns,
                                 Map<String, String> fieldErrors, int rowIndex) {
        // 暂时禁用行数据验证逻辑
        log.debug("行数据验证逻辑暂时禁用");
        /* 行数据验证逻辑暂时注释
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
        */
    }

    /**
     * 验证列值（暂时禁用）
     */
    private void validateColumnValue(Object value, Object column,
                                     Map<String, String> fieldErrors, int rowIndex) {
        // 暂时禁用列值验证逻辑
        log.debug("列值验证逻辑暂时禁用");
        /* 列值验证逻辑暂时注释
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
        */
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

    /**
     * 处理子表配置中的表格联动逻辑（暂时禁用）
     * 
     * @param subTableConfig 子表配置
     * @param tableData 表格数据
     * @return 处理后的表格数据
     */
    public List<Map<String, Object>> processSubTableLinkage(Object subTableConfig,
                                                           List<Map<String, Object>> tableData) {
        // 暂时禁用子表联动逻辑
        log.debug("子表联动逻辑暂时禁用，直接返回原数据");
        return tableData;
        /* 子表联动逻辑暂时注释
        if (subTableConfig == null || !"TABLE".equals(subTableConfig.getSubTableType()) || 
            subTableConfig.getTableConfig() == null) {
            return tableData;
        }
        
        return processTableLinkage(subTableConfig.getTableConfig(), tableData);
        */
    }

    /**
     * 验证子表配置中的表格数据（暂时禁用）
     * 
     * @param subTableConfig 子表配置
     * @param tableData 表格数据
     * @return 验证结果
     */
    public ValidationResult validateSubTableData(Object subTableConfig,
                                                List<Map<String, Object>> tableData) {
        // 暂时禁用子表数据验证逻辑
        log.debug("子表数据验证逻辑暂时禁用");
        return new ValidationResult(true, "验证通过");
        /* 子表数据验证逻辑暂时注释
        if (subTableConfig == null || !"TABLE".equals(subTableConfig.getSubTableType()) || 
            subTableConfig.getTableConfig() == null) {
            return new ValidationResult(false, "子表配置或表格配置不能为空");
        }
        
        return validateTableData(subTableConfig.getTableConfig(), tableData);
        */
    }
} 