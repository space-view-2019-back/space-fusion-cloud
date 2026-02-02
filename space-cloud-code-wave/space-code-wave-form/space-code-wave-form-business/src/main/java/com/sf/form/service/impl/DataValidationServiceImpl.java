package com.sf.form.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.form.model.enums.ProcessFormPropertiesEditPermTypeEnum;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.dto.FormControlConfigDTO;
import com.sf.form.model.entity.DynamicFormMetadata;
import com.sf.form.model.enums.FormControlType;
import com.sf.form.model.enums.WaveFormOptionSourceTypeEnum;
import com.sf.form.service.IDataValidationService;
import com.sf.form.service.feign.SpaceFusionBasicFeignService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 数据验证服务实现
 * 处理动态表单数据的完整验证逻辑
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataValidationServiceImpl implements IDataValidationService {

    private final ObjectMapper objectMapper;
    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    // 常用正则表达式
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[1][3-9][0-9]{9}$");
    
    // 系统字段列表（不允许用户提交）
    private static final Set<String> SYSTEM_FIELDS = new HashSet<>(Arrays.asList(
        "main_id", "user_id", "create_by", "create_time",
        "update_by", "update_time", "del_flag", "process_id", 
        "old_process_record", "data_source"
    ));

    @Override
    public ValidationResult validateFormData(DynamicFormConfigDTO formConfig, DynamicDataInsertDTO insertDTO, Map<String, ProcessFormPropertiesEditPermTypeEnum> allFormEditPermPropertiesMap, DynamicFormMetadata formMetadata) {
        log.debug("开始验证表单数据: {}", formConfig.getFormName());

        Map<String, String> fieldErrors = new HashMap<>();

        // 校验系统字段
        ValidationResult systemFieldResult = validateSystemFields(insertDTO);
        if (!systemFieldResult.isValid()) {
            return systemFieldResult;
        }

        // 验证主表数据
        if (insertDTO.getMainData() != null) {
            ValidationResult mainResult = validateMainTableData(formConfig, insertDTO.getMainData(), allFormEditPermPropertiesMap, formMetadata);
            if (!mainResult.isValid()) {
                if (mainResult.getFieldErrors() != null) {
                    fieldErrors.putAll(mainResult.getFieldErrors());
                } else {
                    return mainResult;
                }
            }
        }

        // 验证子表数据
        if (!CollectionUtils.isEmpty(insertDTO.getSubDataList())) {
            for (Map.Entry<String, List<Map<String, Object>>> entry : insertDTO.getSubDataList().entrySet()) {
                String subTableName = entry.getKey();
                List<Map<String, Object>> subDataList = entry.getValue();

                ValidationResult subResult = validateSubTableData(formConfig, subTableName, subDataList, allFormEditPermPropertiesMap);
                if (!subResult.isValid()) {
                    if (subResult.getFieldErrors() != null) {
                        fieldErrors.putAll(subResult.getFieldErrors());
                    } else {
                        return subResult;
                    }
                }
            }
        }

        if (!fieldErrors.isEmpty()) {
            return new ValidationResult(false, "数据验证失败", fieldErrors);
        }

        return new ValidationResult(true, "验证通过");
    }

    /**
     * 校验系统字段
     * 验证 mainData 和 subDataList 的字段名中不能包含系统字段
     * 
     * @param insertDTO 数据插入DTO
     * @return 验证结果
     */
    private ValidationResult validateSystemFields(DynamicDataInsertDTO insertDTO) {
        // 校验主表数据中的字段名
        if (insertDTO.getMainData() != null && !insertDTO.getMainData().isEmpty()) {
            for (String fieldName : insertDTO.getMainData().keySet()) {
                if (SYSTEM_FIELDS.contains(fieldName)) {
                    return new ValidationResult(false, 
                        String.format("主表字段名【%s】为系统保留字段，不允许提交", fieldName));
                }
            }
        }

        // 校验子表数据中的字段名
        if (!CollectionUtils.isEmpty(insertDTO.getSubDataList())) {
            for (Map.Entry<String, List<Map<String, Object>>> entry : insertDTO.getSubDataList().entrySet()) {
                String subTableName = entry.getKey();
                List<Map<String, Object>> subDataList = entry.getValue();
                
                if (!CollectionUtils.isEmpty(subDataList)) {
                    for (int i = 0; i < subDataList.size(); i++) {
                        Map<String, Object> rowData = subDataList.get(i);
                        if (rowData != null && !rowData.isEmpty()) {
                            for (String fieldName : rowData.keySet()) {
                                if (SYSTEM_FIELDS.contains(fieldName)) {
                                    return new ValidationResult(false, 
                                        String.format("子表【%s】第%d行的字段名【%s】为系统保留字段，不允许提交", 
                                            subTableName, i + 1, fieldName));
                                }
                            }
                        }
                    }
                }
            }
        }

        return new ValidationResult(true, "系统字段校验通过");
    }

    @Override
    public ValidationResult validateMainTableData(DynamicFormConfigDTO formConfig, Map<String, Object> mainData, Map<String, ProcessFormPropertiesEditPermTypeEnum> allFormEditPermPropertiesMap, DynamicFormMetadata formMetadata) {
        log.debug("验证主表数据");

        Map<String, String> fieldErrors = new HashMap<>();

        // 获取主表字段配置（排除已删除的字段和表格类型控件）
        List<FormControlConfigDTO> mainTableControls = formConfig.getControlConfigs().stream()
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> control.getTableConfig() == null)  // 排除表格类型控件（表格=子表）
                .collect(Collectors.toList());

        for (FormControlConfigDTO control : mainTableControls) {
            String fieldName = control.getFieldName();
            Object fieldValue = mainData.get(fieldName);
            // 流程隐藏掉的话就跳过
            ProcessFormPropertiesEditPermTypeEnum processFormPropertiesEditPermTypeEnum = allFormEditPermPropertiesMap.get(formMetadata.getMainTableName() + "." + fieldName);
            if(Objects.nonNull(processFormPropertiesEditPermTypeEnum) && processFormPropertiesEditPermTypeEnum.equals(ProcessFormPropertiesEditPermTypeEnum.HIDDEN)){
                continue;
            }
            FieldValidationResult fieldResult = validateFieldValue(control, fieldValue, control.getLabel());
            if (!fieldResult.isValid()) {
                fieldErrors.put(fieldName, "【"+ control.getLabel() +"】"+fieldResult.getMessage());
            }
        }

        if (!fieldErrors.isEmpty()) {
            return new ValidationResult(false, "主表数据验证失败", fieldErrors);
        }

        return new ValidationResult(true, "主表数据验证通过");
    }

    @Override
    public ValidationResult validateSubTableData(DynamicFormConfigDTO formConfig, String subTableName,
                                                 List<Map<String, Object>> subDataList, Map<String, ProcessFormPropertiesEditPermTypeEnum> allFormEditPermPropertiesMap) {
        log.debug("验证子表数据: {}", subTableName);

        // 查找子表对应的控件配置
        // 通过表格控件的tableConfig.controls获取子表字段配置
        List<FormControlConfigDTO> subTableControls = formConfig.getControlConfigs().stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                .filter(control -> control.getTableConfig().getTableName().equals(subTableName)) // 只获取当前子表的控件配置用于校验
                .flatMap(control -> control.getTableConfig().getControls().stream())  // 获取表格内的控件
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                .collect(Collectors.toList());

        if (subTableControls.isEmpty()) {
            return new ValidationResult(false, "未找到子表控件配置: " + subTableName);
        }

        // 检查是否有表格类型控件
        boolean hasTableControl = subTableControls.stream()
                .anyMatch(control -> FormControlType.TABLE.equals(control.getControlType()));

        if (hasTableControl) {
            // 表格类型子表验证
            return validateTableSubTableData(subTableControls, subDataList);
        } else {
            // 表单类型子表验证
            return validateFormSubTableData(subTableControls, subDataList, subTableName, allFormEditPermPropertiesMap);
        }
    }

    /**
     * 验证表格类型子表数据
     */
    private ValidationResult validateTableSubTableData(List<FormControlConfigDTO> subTableControls,
                                                      List<Map<String, Object>> subDataList) {
        // 查找表格类型控件
        FormControlConfigDTO tableControl = subTableControls.stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .findFirst()
                .orElse(null);

        if (tableControl == null || tableControl.getTableConfig() == null) {
            return new ValidationResult(false, "表格类型子表缺少表格配置");
        }

        // 表格类型子表验证逻辑可以在这里扩展
        // 目前直接返回成功，因为具体的表格数据验证在表格字段验证中处理
        return new ValidationResult(true, "表格子表数据验证通过");
    }

    /**
     * 验证表单类型子表数据
     */
    private ValidationResult validateFormSubTableData(List<FormControlConfigDTO> subTableControls,
                                                     List<Map<String, Object>> subDataList, 
                                                     String subTableName, Map<String, ProcessFormPropertiesEditPermTypeEnum> allFormEditPermPropertiesMap) {
        Map<String, String> fieldErrors = new HashMap<>();

        // 获取子表字段配置（排除已删除的字段）
        List<FormControlConfigDTO> validControls = subTableControls.stream()
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                .collect(Collectors.toList());

        if (CollectionUtils.isEmpty(validControls)) {
            return new ValidationResult(true, "子表无字段配置，跳过验证");
        }

        for (int i = 0; i < subDataList.size(); i++) {
            Map<String, Object> rowData = subDataList.get(i);
            
            for (FormControlConfigDTO control : validControls) {
                String fieldName = control.getFieldName();
                Object fieldValue = rowData.get(fieldName);

                // 跳过隐藏的字段
                ProcessFormPropertiesEditPermTypeEnum processFormPropertiesEditPermTypeEnum = allFormEditPermPropertiesMap.get(subTableName + "." + fieldName);
                if(Objects.nonNull(processFormPropertiesEditPermTypeEnum) && processFormPropertiesEditPermTypeEnum.equals(ProcessFormPropertiesEditPermTypeEnum.HIDDEN)){
                    continue;
                }

                FieldValidationResult fieldResult = validateFieldValue(control, fieldValue, control.getLabel());
                if (!fieldResult.isValid()) {
                    fieldErrors.put(String.format("%s_row_%d_%s", subTableName, i + 1, fieldName),
                                   String.format("子表【%s】第%d行的【%s】%s", subTableName, i + 1, control.getLabel(), fieldResult.getMessage()));
                }
            }
        }

        if (!fieldErrors.isEmpty()) {
            return new ValidationResult(false, "子表数据验证失败", fieldErrors);
        }

        return new ValidationResult(true, "子表数据验证通过");
    }

    @Override
    public FieldValidationResult validateFieldValue(FormControlConfigDTO controlConfig, Object fieldValue, String fieldLabelName) {
        // 必填验证
        if (Boolean.TRUE.equals(controlConfig.getRequired()) && isEmpty(fieldValue)) {
            return new FieldValidationResult(false, "不能为空");
        }

        // 如果值为空且非必填，则验证通过
        if (isEmpty(fieldValue)) {
            return new FieldValidationResult(true, "验证通过");
        }

        // 根据控件类型进行特定验证
        FormControlType controlType = controlConfig.getControlType();
        
        switch (controlType) {
            case SINGLE_TEXT:
                return validateSingleTextField(controlConfig, fieldValue);
            case MULTI_TEXT:
                return validateMultiTextFieldValue(controlConfig, fieldValue);
            case NUMBER:
                return validateNumberFieldValue(controlConfig, fieldValue);
            case PHONE:
                return validatePhoneField(controlConfig, fieldValue);
            case DATE:
                return validateDateField(controlConfig, fieldValue);
            case RADIO:
            case DROPDOWN_SINGLE:
            case CHECKBOX:
            case DROPDOWN_MULTI:
                return validateOptionField(controlConfig, fieldValue);
            case DEPARTMENT_MULTI:
            case CONTACT_PERSON_MULTI:
                return validateMultiSelectFieldValue(controlConfig, fieldValue);
            case TABLE:
                return validateTableFieldValue(controlConfig, fieldValue);
            case IMAGE:
            case ATTACHMENT:
                return validateFileFieldValue(controlConfig, fieldValue);
            case DATE_RANGE:
                return validateDateRangeField(controlConfig, fieldValue);
            default:
                return new FieldValidationResult(true, "验证通过");
        }
    }

    /**
     * 验证日期范围字段
     */
    private FieldValidationResult validateDateRangeField(FormControlConfigDTO controlConfig, Object fieldValue) {
        try {
            if (fieldValue == null) {
                return new FieldValidationResult(false, "日期范围不能为空");
            }

            List<String> dateRange;
            if (fieldValue instanceof String) {
                // JSON字符串格式
                dateRange = objectMapper.readValue((String) fieldValue, new TypeReference<List<String>>() {});
            } else if (fieldValue instanceof List) {
                // 直接是List格式
                @SuppressWarnings("unchecked")
                List<String> temp = (List<String>) fieldValue;
                dateRange = temp;
            } else {
                return new FieldValidationResult(false, "日期范围字段格式不正确");
            }

            // 验证日期范围必须包含两个值
            if (dateRange == null || dateRange.size() != 2) {
                return new FieldValidationResult(false, "日期范围必须包含开始时间和结束时间");
            }

            String startDateStr = dateRange.get(0);
            String endDateStr = dateRange.get(1);

            // 验证开始时间和结束时间都不能为空
            if (!StringUtils.hasText(startDateStr) || !StringUtils.hasText(endDateStr)) {
                return new FieldValidationResult(false, "开始时间和结束时间都不能为空");
            }

            // 解析日期时间格式
            DateTimeFormatter formatter;
            if (controlConfig.getDateConfig() != null && StringUtils.hasText(controlConfig.getDateConfig().getFormat())) {
                formatter = DateTimeFormatter.ofPattern(controlConfig.getDateConfig().getFormat());
            } else {
                // 默认使用ISO格式
                throw new InvalidParamException("配置表单的时候未传入日期格式，请联系管理员！");
            }
            Boolean showTime = controlConfig.getDateConfig().getShowTime();
            if(Objects.isNull(showTime)){
                throw new InvalidParamException("配置表单的时候未传入日期标识showTime，请联系管理员！");
            }
            if(showTime){
                LocalDateTime startDateTime = LocalDateTime.parse(startDateStr, formatter);
                LocalDateTime endDateTime = LocalDateTime.parse(endDateStr, formatter);
                // 验证开始时间不能在结束时间之后
                if (startDateTime.isAfter(endDateTime)) {
                    return new FieldValidationResult(false, "开始时间不能晚于结束时间");
                }
            } else {
                LocalDate startDate = LocalDate.parse(startDateStr, formatter);
                LocalDate endDate = LocalDate.parse(endDateStr, formatter);
                // 验证开始时间不能在结束时间之后
                if (startDate.isAfter(endDate)) {
                    return new FieldValidationResult(false, "开始时间不能晚于结束时间");
                }
            }
            return new FieldValidationResult(true, "验证通过");

        } catch (DateTimeParseException e) {
            return new FieldValidationResult(false, "日期时间格式不正确");
        } catch (Exception e) {
            return new FieldValidationResult(false, "日期范围字段解析失败: " + e.getMessage());
        }
    }


    @Override
    public ValidationResult validateFileField(FormControlConfigDTO controlConfig, List<String> fileUrls) {
        if (CollectionUtils.isEmpty(fileUrls)) {
            if (Boolean.TRUE.equals(controlConfig.getRequired())) {
                return new ValidationResult(false, "文件不能为空");
            }
            return new ValidationResult(true, "验证通过");
        }

        FormControlConfigDTO.FileConfigDTO fileConfig = controlConfig.getFileConfig();
        if (fileConfig == null) {
            return new ValidationResult(true, "无文件配置，跳过验证");
        }

        // 验证文件数量
        if (fileConfig.getMaxFileCount() != null && fileUrls.size() > fileConfig.getMaxFileCount()) {
            return new ValidationResult(false, 
                String.format("文件数量超过限制，最多允许%d个文件", fileConfig.getMaxFileCount()));
        }

        // 验证文件类型
        if (!CollectionUtils.isEmpty(fileConfig.getAllowedFileTypes())) {
            for (String url : fileUrls) {
                String fileExtension = getFileExtension(url);
                if (!fileConfig.getAllowedFileTypes().contains(fileExtension.toLowerCase())) {
                    return new ValidationResult(false, 
                        String.format("不支持的文件类型: %s，允许的类型: %s", 
                                      fileExtension, String.join(", ", fileConfig.getAllowedFileTypes())));
                }
            }
        }

        return new ValidationResult(true, "文件验证通过");
    }

    @Override
    public ValidationResult validateMultiSelectField(FormControlConfigDTO controlConfig, List<Long> selectedIds) {
        if (CollectionUtils.isEmpty(selectedIds)) {
            if (Boolean.TRUE.equals(controlConfig.getRequired())) {
                return new ValidationResult(false, "至少需要选择一项");
            }
            return new ValidationResult(true, "验证通过");
        }

        // 验证ID的有效性
        String controlType = controlConfig.getControlType().getCode();
        
        // 验证ID格式（必须为正数）
        for (Long id : selectedIds) {
            if (id == null || id <= 0) {
                return new ValidationResult(false, "选择的ID无效，必须为正数");
            }
        }
        
        // 验证重复ID
        Set<Long> uniqueIds = new HashSet<>(selectedIds);
        if (uniqueIds.size() != selectedIds.size()) {
            return new ValidationResult(false, "存在重复选择，请检查");
        }
        
        try {
            // 根据控件类型进行特定验证
            switch (controlType.toLowerCase()) {
                case "department_multi":
                    return validateDepartmentIds(selectedIds);
                case "contact_person_multi":
                    return validateContactPersonIds(selectedIds);
                default:
                    log.debug("控件类型 {} 暂不支持ID存在性验证", controlType);
                    break;
            }
            
        } catch (Exception e) {
            log.error("多选字段ID验证失败: controlType={}, ids={}", controlType, selectedIds, e);
            return new ValidationResult(false, "ID验证失败: " + e.getMessage());
        }

        return new ValidationResult(true, "多选验证通过");
    }
    
    /**
     * 验证部门ID是否存在
     */
    private ValidationResult validateDepartmentIds(List<Long> departmentIds) {

        CommonResponse<Map<Long, String>> mapCommonResponse = spaceFusionBasicFeignService.nameMapped();
        Map<Long, String> nameMappedMap = mapCommonResponse.getInfo();

        // 这里可以调用部门服务验证部门ID是否存在
        // 由于没有具体的部门服务，这里做基础验证
        for (Long deptId : departmentIds) {
            // 根据nameMappedMap的key查询是否存在
            if (!nameMappedMap.containsKey(deptId)) {
                return new ValidationResult(false, "部门ID不存在: " + deptId);
            }
        }
        log.debug("部门ID验证通过: {}", departmentIds);
        return new ValidationResult(true, "部门ID验证通过");
        
        // 实际项目中可以这样实现：
        // try {
        //     List<Department> departments = departmentService.getByIds(departmentIds);
        //     if (departments.size() != departmentIds.size()) {
        //         return new ValidationResult(false, "部分部门不存在，请检查选择");
        //     }
        //     return new ValidationResult(true, "部门验证通过");
        // } catch (Exception e) {
        //     return new ValidationResult(false, "部门验证失败: " + e.getMessage());
        // }
    }
    
    /**
     * 验证联系人ID是否存在
     */
    private ValidationResult validateContactPersonIds(List<Long> contactIds) {

        CommonResponse<Map<Long, UserBasicInfoVo>> useredBasicMap = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userBasicInfoMap = useredBasicMap.getInfo();

        // 这里可以调用用户服务验证用户ID是否存在
        // 由于没有具体的用户服务，这里做基础验证
        for (Long contactId : contactIds) {
            // 根据userBasicInfoMap的key查询是否存在
            if (!userBasicInfoMap.containsKey(contactId)) {
                return new ValidationResult(false, "联系人ID不存在: " + contactId);
            }
        }
        
        log.debug("联系人ID验证通过: {}", contactIds);
        return new ValidationResult(true, "联系人ID验证通过");
        
        // 实际项目中可以这样实现：
        // try {
        //     List<User> users = userService.getByIds(contactIds);
        //     if (users.size() != contactIds.size()) {
        //         return new ValidationResult(false, "部分联系人不存在，请检查选择");
        //     }
        //     return new ValidationResult(true, "联系人验证通过");
        // } catch (Exception e) {
        //     return new ValidationResult(false, "联系人验证失败: " + e.getMessage());
        // }
    }

    @Override
    public ValidationResult validateNumberPrecision(FormControlConfigDTO.NumberConfigDTO numberConfig, Object value) {
        if (value == null || numberConfig == null) {
            return new ValidationResult(true, "验证通过");
        }

        try {
            BigDecimal decimal = new BigDecimal(value.toString());
            
            // 验证整数位数
            if (numberConfig.getIntegerDigits() != null) {
                int integerDigits = decimal.precision() - decimal.scale();
                if (integerDigits > numberConfig.getIntegerDigits()) {
                    return new ValidationResult(false, 
                        String.format("整数位数超过限制，最多%d位", numberConfig.getIntegerDigits()));
                }
            }
            
            // 验证小数位数
            if (numberConfig.getDecimalDigits() != null) {
                if (decimal.scale() > numberConfig.getDecimalDigits()) {
                    return new ValidationResult(false, 
                        String.format("小数位数超过限制，最多%d位", numberConfig.getDecimalDigits()));
                }
            }
            
            // 验证数值范围
            double doubleValue = decimal.doubleValue();
            if (numberConfig.getMinValue() != null && doubleValue < numberConfig.getMinValue()) {
                return new ValidationResult(false, 
                    String.format("数值不能小于%s", numberConfig.getMinValue()));
            }
            
            if (numberConfig.getMaxValue() != null && doubleValue > numberConfig.getMaxValue()) {
                return new ValidationResult(false, 
                    String.format("数值不能大于%s", numberConfig.getMaxValue()));
            }
            
        } catch (NumberFormatException e) {
            return new ValidationResult(false, "数值格式不正确");
        }

        return new ValidationResult(true, "数字精度验证通过");
    }

    /**
     * 验证单行文本字段
     */
    private FieldValidationResult validateSingleTextField(FormControlConfigDTO controlConfig, Object fieldValue) {
        String text = fieldValue.toString();
        
        // 验证长度
        if (controlConfig.getFieldLength() != null && text.length() > controlConfig.getFieldLength()) {
            return new FieldValidationResult(false, 
                String.format("长度超过限制，最多%d个字符", controlConfig.getFieldLength()));
        }
        
        return new FieldValidationResult(true, "验证通过");
    }

    /**
     * 验证多行文本字段
     */
    private FieldValidationResult validateMultiTextFieldValue(FormControlConfigDTO controlConfig, Object fieldValue) {
        String text = fieldValue.toString();
        
        // 多行文本通常没有严格的长度限制，但可以设置合理的上限
        if (text.length() > 10000) {
            return new FieldValidationResult(false, "文本内容过长，最多10000个字符");
        }
        
        return new FieldValidationResult(true, "验证通过");
    }

    /**
     * 验证数字字段
     */
    private FieldValidationResult validateNumberFieldValue(FormControlConfigDTO controlConfig, Object fieldValue) {
        try {
            // 尝试转换为数字
            BigDecimal decimal = new BigDecimal(fieldValue.toString());
            
            // 验证数字精度
            if (controlConfig.getNumberConfig() != null) {
                ValidationResult precisionResult = validateNumberPrecision(controlConfig.getNumberConfig(), fieldValue);
                if (!precisionResult.isValid()) {
                    return new FieldValidationResult(false, precisionResult.getMessage());
                }
            } else {
                 // 默认最多10位
                int maxIntegerDigits = 10;
                int integerDigits = decimal.precision() - decimal.scale();
                if (integerDigits > maxIntegerDigits) {
                    return new FieldValidationResult(false,
                        String.format("整数位数超过限制，最多%d位", maxIntegerDigits));
                }

                // 默认最多2位
                int maxDecimalDigits =  2;
                if (decimal.scale() > maxDecimalDigits) {
                    return new FieldValidationResult(false,
                        String.format("小数位数超过限制，最多%d位", maxDecimalDigits));
                }
            }
            
            return new FieldValidationResult(true, "验证通过", decimal);
            
        } catch (NumberFormatException e) {
            return new FieldValidationResult(false, "数值格式不正确");
        }
    }

    /**
     * 验证电话字段
     */
    private FieldValidationResult validatePhoneField(FormControlConfigDTO controlConfig, Object fieldValue) {
        String phone = fieldValue.toString();
        
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            return new FieldValidationResult(false, "手机号格式不正确");
        }
        
        return new FieldValidationResult(true, "验证通过");
    }

    /**
     * 验证日期字段
     */
    private FieldValidationResult validateDateField(FormControlConfigDTO controlConfig, Object fieldValue) {
        try {
            String dateStr = fieldValue.toString();
            
            // 根据配置的格式验证日期
            if (controlConfig.getDateConfig() != null && StringUtils.hasText(controlConfig.getDateConfig().getFormat())) {
                String format = controlConfig.getDateConfig().getFormat();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
                
                if (Boolean.TRUE.equals(controlConfig.getDateConfig().getShowTime())) {
                    LocalDateTime.parse(dateStr, formatter);
                } else {
                    // 处理日期字符串可能包含时分秒的情况
                    if (dateStr.contains(" ") || dateStr.contains("T")) {
                        // 提取时分秒部分
                        String timePart;
                        String datePart;
                        
                        if (dateStr.contains(" ")) {
                            String[] parts = dateStr.split(" ", 2);
                            datePart = parts[0];
                            timePart = parts.length > 1 ? parts[1] : "";
                        } else {
                            String[] parts = dateStr.split("T", 2);
                            datePart = parts[0];
                            timePart = parts.length > 1 ? parts[1] : "";
                        }
                        
                        // 检查时分秒是否为全0
                        if (StringUtils.hasText(timePart)) {
                            // 匹配 00:00:00 或 00:00:00.0 或 00:00:00.000 等格式
                            if (timePart.matches("00:00:00(\\.0+)?")) {
                                // 时分秒为全0，只保留日期部分
                                dateStr = datePart;
                            } else {
                                // 时分秒不为全0，返回错误
                                return new FieldValidationResult(false, "日期格式不正确，不应包含非零时分秒");
                            }
                        }
                    }
                    
                    LocalDate.parse(dateStr, formatter);
                }
            } else {
                // 默认使用ISO格式
                if (dateStr.contains("T")) {
                    LocalDateTime.parse(dateStr);
                } else {
                    LocalDate.parse(dateStr);
                }
            }
            
            return new FieldValidationResult(true, "验证通过");
            
        } catch (DateTimeParseException e) {
            return new FieldValidationResult(false, "日期格式不正确");
        }
    }

    /**
     * 验证选项字段（单选、多选）
     */
    private FieldValidationResult validateOptionField(FormControlConfigDTO controlConfig, Object fieldValue) {
        if(WaveFormOptionSourceTypeEnum.REMOTE.equals(controlConfig.getOptionSourceType())){
            return new FieldValidationResult(true, "[validateOptionField]远程选项，跳过验证");
        }
        if (CollectionUtils.isEmpty(controlConfig.getOptions())) {
            return new FieldValidationResult(true, "[validateOptionField]无选项配置，跳过验证");
        }

        String value = fieldValue.toString();
        FormControlType controlType = controlConfig.getControlType();
        if(FormControlType.RADIO.equals(controlType) || FormControlType.DROPDOWN_SINGLE.equals(controlType)){
            boolean validOption = controlConfig.getOptions().stream()
                    .anyMatch(option -> Objects.equals(option.getValue(), value));

            if (!validOption) {
                return new FieldValidationResult(false, "[validateOptionField]选项值不在有效范围内");
            }
        } else if(FormControlType.CHECKBOX.equals(controlType) || FormControlType.DROPDOWN_MULTI.equals(controlType)){
            String jsonStr = fieldValue.toString();
            try {
                @SuppressWarnings("unchecked")
                List<String> keys = objectMapper.readValue(jsonStr, List.class);
                if(CollectionUtils.isEmpty(keys)){
                    return new FieldValidationResult(false, "[validateOptionField]选项数据不能为空");
                }
                for (String key : keys) {
                    boolean validOption = controlConfig.getOptions().stream()
                            .anyMatch(option -> Objects.equals(option.getValue(), key));
                    if (!validOption) {
                        return new FieldValidationResult(false, "[validateOptionField]选项值不在有效范围内2");
                    }
                }
            } catch (Exception e) {
                return new FieldValidationResult(false, "[validateOptionField]多选数据格式不正确，应为JSON数组");
            }
        } else {
            throw new InvalidParamException("[validateOptionField]不支持的控件类型");
        }
        return new FieldValidationResult(true, "验证通过");
    }

    /**
     * 验证多选字段值
     */
    private FieldValidationResult validateMultiSelectFieldValue(FormControlConfigDTO controlConfig, Object fieldValue) {
        try {
            if (fieldValue instanceof String) {
                // JSON字符串格式
                List<Long> ids = objectMapper.readValue((String) fieldValue, new TypeReference<List<Long>>() {});
                ValidationResult result = validateMultiSelectField(controlConfig, ids);
                return new FieldValidationResult(result.isValid(), result.getMessage(), ids);
            } else if (fieldValue instanceof List) {
                // 直接是List格式
                @SuppressWarnings("unchecked")
                List<Long> ids = (List<Long>) fieldValue;
                ValidationResult result = validateMultiSelectField(controlConfig, ids);
                return new FieldValidationResult(result.isValid(), result.getMessage(), ids);
            } else {
                return new FieldValidationResult(false, "多选字段格式不正确");
            }
        } catch (Exception e) {
            return new FieldValidationResult(false, "多选字段格式解析失败: " + e.getMessage());
        }
    }


    /**
     * 验证表格字段值
     * 注意：表格配置现在在子表配置中，此方法主要用于兼容性
     * 
     * @param controlConfig 控件配置
     * @param fieldValue 字段值
     * @return 验证结果
     */
    private FieldValidationResult validateTableFieldValue(FormControlConfigDTO controlConfig, Object fieldValue) {
        try {
            if (fieldValue instanceof String) {
                // JSON字符串格式
                List<Map<String, Object>> tableData = objectMapper.readValue((String) fieldValue, 
                        new TypeReference<List<Map<String, Object>>>() {});
                
                // 表格配置现在在子表配置中，这里只做基本格式验证
                log.debug("表格字段基本格式验证通过");
                
                return new FieldValidationResult(true, "验证通过", tableData);
            } else {
                return new FieldValidationResult(false, "表格字段格式不正确");
            }
        } catch (Exception e) {
            return new FieldValidationResult(false, "表格字段格式解析失败: " + e.getMessage());
        }
    }

    /**
     * 验证文件字段值
     */
    private FieldValidationResult validateFileFieldValue(FormControlConfigDTO controlConfig, Object fieldValue) {
        try {
            if (fieldValue instanceof String) {
                // JSON字符串格式
                List<String> fileUrls = objectMapper.readValue((String) fieldValue, new TypeReference<List<String>>() {});
                ValidationResult result = validateFileField(controlConfig, fileUrls);
                return new FieldValidationResult(result.isValid(), result.getMessage(), fileUrls);
            } else if (fieldValue instanceof List) {
                // 直接是List格式
                @SuppressWarnings("unchecked")
                List<String> fileUrls = (List<String>) fieldValue;
                ValidationResult result = validateFileField(controlConfig, fileUrls);
                return new FieldValidationResult(result.isValid(), result.getMessage(), fileUrls);
            } else {
                return new FieldValidationResult(false, "文件字段格式不正确");
            }
        } catch (Exception e) {
            return new FieldValidationResult(false, "文件字段格式解析失败: " + e.getMessage());
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        if (!StringUtils.hasText(fileName)) {
            return "";
        }
        
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == fileName.length() - 1) {
            return "";
        }
        
        return fileName.substring(lastDotIndex + 1);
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