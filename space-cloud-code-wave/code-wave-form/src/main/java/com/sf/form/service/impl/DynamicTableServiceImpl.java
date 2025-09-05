package com.sf.form.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.dao.mapper.DynamicTableMapper;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.dto.FormControlConfigDTO;
import com.sf.form.service.IDynamicTableService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 动态表生成器Service实现类
 * 负责根据表单配置动态创建和管理PostgreSQL数据表
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DynamicTableServiceImpl implements IDynamicTableService {

    private final DynamicTableMapper dynamicTableMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createTable(String mainTableName, DynamicFormConfigDTO configDTO) throws Exception {
        log.info("开始创建动态表: {}", mainTableName);

        if (!StringUtils.hasText(mainTableName)) {
            throw new InvalidParamException("主表名称不能为空");
        }

        if (configDTO == null || CollectionUtils.isEmpty(configDTO.getControlConfigs())) {
            throw new InvalidParamException("表单配置不能为空");
        }

        try {
            // 1. 检查表是否已存在
            if (tableExists(mainTableName)) {
                throw new InvalidParamException("表已存在: " + mainTableName);
            }

            // 2. 创建主表
            createMainTable(mainTableName, configDTO);

            // 3. 创建子表（如果有）
            createSubTables(mainTableName, configDTO);

            log.info("动态表创建成功: {}", mainTableName);

        } catch (Exception e) {
            log.error("创建动态表失败: {}", mainTableName, e);
            throw new Exception("创建动态表失败: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dropTable(String mainTableName) throws Exception {
        log.info("开始删除动态表: {}", mainTableName);

        try {
            // 1. 删除子表（先删除子表，避免外键约束）
            dropSubTables(mainTableName);

            // 2. 删除主表
            String dropMainTableSql = "DROP TABLE IF EXISTS " + mainTableName + " CASCADE";
            executeDDL(dropMainTableSql);

            log.info("动态表删除成功: {}", mainTableName);

        } catch (Exception e) {
            log.error("删除动态表失败: {}", mainTableName, e);
            throw new Exception("删除动态表失败: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean tableExists(String tableName) {
        try {
            int count = dynamicTableMapper.checkTableExists(tableName);
            return count > 0;
        } catch (Exception e) {
            log.error("检查表是否存在失败: {}", tableName, e);
            return false;
        }
    }

    @Override
    public List<TableColumnInfo> getTableColumns(String tableName) {
        try {
            List<Map<String, Object>> columnMaps = dynamicTableMapper.queryTableColumns(tableName);
            return columnMaps.stream().map(this::mapToTableColumnInfo).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询表字段信息失败: {}", tableName, e);
            throw new InvalidParamException("查询表字段信息失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncTableStructure(String mainTableName, DynamicFormConfigDTO oldConfigDTO,
                                   DynamicFormConfigDTO newConfigDTO) throws Exception {
        log.info("开始同步表结构: {}", mainTableName);

        try {
            // 1. 同步主表结构
            syncMainTableStructure(mainTableName, oldConfigDTO, newConfigDTO);
            
            // 2. 同步子表结构
            syncSubTableStructure(mainTableName, oldConfigDTO, newConfigDTO);
            
            log.info("表结构同步完成: {}", mainTableName);

        } catch (Exception e) {
            log.error("同步表结构失败: {}", mainTableName, e);
            throw new Exception("同步表结构失败: " + e.getMessage(), e);
        }
    }

    /**
     * 同步主表结构
     */
    private void syncMainTableStructure(String mainTableName, DynamicFormConfigDTO oldConfigDTO,
                                        DynamicFormConfigDTO newConfigDTO) throws Exception {
        log.debug("开始同步主表结构: {}", mainTableName);

        // 获取旧配置中的主表字段
        List<FormControlConfigDTO> oldMainControls = oldConfigDTO.getControlConfigs().stream()
                .filter(control -> control.getMainTableField() != null && control.getMainTableField())
                .collect(Collectors.toList());

        // 获取新配置中的主表字段
        List<FormControlConfigDTO> newMainControls = newConfigDTO.getControlConfigs().stream()
                .filter(control -> control.getMainTableField() != null && control.getMainTableField())
                .collect(Collectors.toList());

        // 比较字段变化并生成DDL
        compareAndAlterTableFields(mainTableName, oldMainControls, newMainControls);
    }

    /**
     * 同步子表结构
     */
    private void syncSubTableStructure(String mainTableName, DynamicFormConfigDTO oldConfigDTO,
                                       DynamicFormConfigDTO newConfigDTO) throws Exception {
        log.debug("开始同步子表结构");

        // 处理旧子表配置
        Map<String, List<FormControlConfigDTO>> oldSubTables = new HashMap<>();
        if (!CollectionUtils.isEmpty(oldConfigDTO.getSubTableConfigs())) {
            for (DynamicFormConfigDTO.SubTableConfigDTO subTableConfig : oldConfigDTO.getSubTableConfigs()) {
                String subTableName = subTableConfig.getSubTableName();
                List<FormControlConfigDTO> subControls = oldConfigDTO.getControlConfigs().stream()
                        .filter(control -> control.getMainTableField() != null && !control.getMainTableField()
                                && subTableName.equals(control.getSubTableName()))
                        .collect(Collectors.toList());
                oldSubTables.put(subTableName, subControls);
            }
        }

        // 处理新子表配置
        Map<String, List<FormControlConfigDTO>> newSubTables = new HashMap<>();
        if (!CollectionUtils.isEmpty(newConfigDTO.getSubTableConfigs())) {
            for (DynamicFormConfigDTO.SubTableConfigDTO subTableConfig : newConfigDTO.getSubTableConfigs()) {
                String subTableName = subTableConfig.getSubTableName();
                List<FormControlConfigDTO> subControls = newConfigDTO.getControlConfigs().stream()
                        .filter(control -> control.getMainTableField() != null && !control.getMainTableField()
                                && subTableName.equals(control.getSubTableName()))
                        .collect(Collectors.toList());
                newSubTables.put(subTableName, subControls);
            }
        }

        // 处理删除的子表
        for (String oldSubTableName : oldSubTables.keySet()) {
            if (!newSubTables.containsKey(oldSubTableName)) {
                log.info("删除子表: {}", oldSubTableName);
                dropSubTable(oldSubTableName);
            }
        }

        // 处理新增的子表
        for (Map.Entry<String, List<FormControlConfigDTO>> entry : newSubTables.entrySet()) {
            String subTableName = entry.getKey();
            if (!oldSubTables.containsKey(subTableName)) {
                log.info("创建新子表: {}", subTableName);
                // 找到子表配置
                DynamicFormConfigDTO.SubTableConfigDTO subTableConfig = newConfigDTO.getSubTableConfigs().stream()
                        .filter(config -> config.getSubTableName().equals(subTableName))
                        .findFirst()
                        .orElse(null);
                if (subTableConfig != null) {
                    createSubTable(mainTableName, subTableConfig, newConfigDTO);
                }
            } else {
                // 同步现有子表的字段变化
                compareAndAlterTableFields(subTableName, oldSubTables.get(subTableName), entry.getValue());
            }
        }
    }

    /**
     * 比较字段变化并执行ALTER TABLE语句
     */
    private void compareAndAlterTableFields(String tableName, List<FormControlConfigDTO> oldControls,
                                            List<FormControlConfigDTO> newControls) throws Exception {
        log.debug("比较表 {} 的字段变化", tableName);

        // 建立旧字段映射
        Map<String, FormControlConfigDTO> oldFieldMap = oldControls.stream()
                .collect(Collectors.toMap(FormControlConfigDTO::getFieldName, control -> control));

        // 建立新字段映射
        Map<String, FormControlConfigDTO> newFieldMap = newControls.stream()
                .collect(Collectors.toMap(FormControlConfigDTO::getFieldName, control -> control));

        // 1. 找出新增字段
        for (FormControlConfigDTO newControl : newControls) {
            if (!oldFieldMap.containsKey(newControl.getFieldName())) {
                log.info("新增字段: {}.{}", tableName, newControl.getFieldName());
                addTableColumn(tableName, newControl);
            }
        }

        // 2. 找出删除字段
        for (FormControlConfigDTO oldControl : oldControls) {
            if (!newFieldMap.containsKey(oldControl.getFieldName())) {
                log.info("删除字段: {}.{}", tableName, oldControl.getFieldName());
                dropTableColumn(tableName, oldControl.getFieldName());
            }
        }

        // 3. 找出修改字段（字段名相同但类型、长度等属性变化）
        for (FormControlConfigDTO newControl : newControls) {
            FormControlConfigDTO oldControl = oldFieldMap.get(newControl.getFieldName());
            if (oldControl != null && isFieldChanged(oldControl, newControl)) {
                log.info("修改字段: {}.{}", tableName, newControl.getFieldName());
                alterTableColumn(tableName, oldControl, newControl);
            }
        }
    }

    /**
     * 添加表字段
     */
    private void addTableColumn(String tableName, FormControlConfigDTO control) throws Exception {
        StringBuilder sql = new StringBuilder();
        sql.append("ALTER TABLE ").append(tableName);
        sql.append(" ADD COLUMN ").append(buildColumnDefinition(control));

        log.debug("添加字段SQL: {}", sql.toString());
        executeDDL(sql.toString());

        // 添加字段注释（buildColumnDefinition中已经包含了注释逻辑，这里保持一致性）
        if (StringUtils.hasText(control.getLabel())) {
            String commentSql = String.format("COMMENT ON COLUMN %s.%s IS '%s'",
                    tableName, control.getFieldName(), control.getLabel());
            log.debug("添加字段注释SQL: {}", commentSql);
            executeDDL(commentSql);
        }
    }

    /**
     * 删除表字段
     */
    private void dropTableColumn(String tableName, String fieldName) throws Exception {
        String sql = String.format("ALTER TABLE %s DROP COLUMN IF EXISTS %s CASCADE",
                tableName, fieldName);
        executeDDL(sql);
    }

    /**
     * 修改表字段
     */
    private void alterTableColumn(String tableName, FormControlConfigDTO oldControl,
                                  FormControlConfigDTO newControl) throws Exception {
        String fieldName = newControl.getFieldName();
        
        // 🔧 修复：使用与创建表相同的数据类型处理逻辑
        String newDataType = getPostgresDataTypeWithConfig(newControl);

        // 修改字段类型
        String alterTypeSql = String.format("ALTER TABLE %s ALTER COLUMN %s TYPE %s",
                tableName, fieldName, newDataType);
        
        log.debug("修改字段类型SQL: {}", alterTypeSql);
        executeDDL(alterTypeSql);

        // 修改字段约束（必填/可空）
        String nullConstraintSql;
        if (newControl.getRequired() != null && newControl.getRequired()) {
            nullConstraintSql = String.format("ALTER TABLE %s ALTER COLUMN %s SET NOT NULL",
                    tableName, fieldName);
        } else {
            nullConstraintSql = String.format("ALTER TABLE %s ALTER COLUMN %s DROP NOT NULL",
                    tableName, fieldName);
        }
        
        try {
            log.debug("修改字段约束SQL: {}", nullConstraintSql);
            executeDDL(nullConstraintSql);
        } catch (Exception e) {
            log.warn("修改字段约束失败，可能是数据不兼容: {}", e.getMessage());
        }

        // 🔧 新增：处理默认值变更
        handleDefaultValueChange(tableName, fieldName, oldControl, newControl);

        // 更新字段注释
        if (StringUtils.hasText(newControl.getLabel())) {
            String commentSql = String.format("COMMENT ON COLUMN %s.%s IS '%s'",
                    tableName, fieldName, newControl.getLabel());
            log.debug("更新字段注释SQL: {}", commentSql);
            executeDDL(commentSql);
        }
    }

    /**
     * 处理默认值变更
     */
    private void handleDefaultValueChange(String tableName, String fieldName, 
                                         FormControlConfigDTO oldControl, 
                                         FormControlConfigDTO newControl) throws Exception {
        
        String oldDefaultValue = oldControl.getDefaultValue();
        String newDefaultValue = newControl.getDefaultValue();
        
        // 判断默认值是否发生变更
        boolean defaultValueChanged = !Objects.equals(oldDefaultValue, newDefaultValue);
        
        if (defaultValueChanged) {
            if (StringUtils.hasText(newDefaultValue)) {
                // 设置新的默认值
                String setDefaultSql = String.format("ALTER TABLE %s ALTER COLUMN %s SET DEFAULT '%s'",
                        tableName, fieldName, newDefaultValue.replace("'", "''"));
                log.debug("设置字段默认值SQL: {}", setDefaultSql);
                executeDDL(setDefaultSql);
                
            } else {
                // 删除默认值
                String dropDefaultSql = String.format("ALTER TABLE %s ALTER COLUMN %s DROP DEFAULT",
                        tableName, fieldName);
                log.debug("删除字段默认值SQL: {}", dropDefaultSql);
                
                try {
                    executeDDL(dropDefaultSql);
                } catch (Exception e) {
                    log.warn("删除字段默认值失败，可能字段本来就没有默认值: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * 删除子表
     */
    private void dropSubTable(String subTableName) throws Exception {
        String sql = "DROP TABLE IF EXISTS " + subTableName + " CASCADE";
        executeDDL(sql);
    }

    /**
     * 判断字段是否发生变化
     */
    private boolean isFieldChanged(FormControlConfigDTO oldControl, FormControlConfigDTO newControl) {
        // 比较控件类型
        if (!oldControl.getControlType().equals(newControl.getControlType())) {
            return true;
        }

        // 比较字段长度
        Integer oldLength = oldControl.getFieldLength();
        Integer newLength = newControl.getFieldLength();
        if (!Objects.equals(oldLength, newLength)) {
            return true;
        }

        // 比较必填属性
        Boolean oldRequired = oldControl.getRequired();
        Boolean newRequired = newControl.getRequired();
        if (!Objects.equals(oldRequired, newRequired)) {
            return true;
        }

        // 比较标签
        if (!Objects.equals(oldControl.getLabel(), newControl.getLabel())) {
            return true;
        }

        return false;
    }

    @Override
    public void executeDDL(String sql) throws Exception {
        if (!StringUtils.hasText(sql)) {
            throw new InvalidParamException("DDL语句不能为空");
        }

        try {
            log.debug("执行DDL语句: {}", sql);
            dynamicTableMapper.executeDDL(sql);
        } catch (Exception e) {
            log.error("执行DDL语句失败: {}", sql, e);
            throw new Exception("执行DDL语句失败: " + e.getMessage(), e);
        }
    }

    /**
     * 规范化PostgreSQL对象名称
     * PostgreSQL中未加引号的标识符会转为小写，确保一致性
     */
    private String normalizeIdentifier(String identifier) {
        if (!StringUtils.hasText(identifier)) {
            return identifier;
        }
        // PostgreSQL标识符规范化为小写
        return identifier.toLowerCase();
    }

    @Override
    public String getPostgresDataType(String controlType, Integer fieldLength) {
        if (!StringUtils.hasText(controlType)) {
            return "VARCHAR(255)";
        }

        // 控件类型到PostgreSQL数据类型的映射
        switch (controlType.toLowerCase()) {
            case "single_text":
            case "phone":
            case "responsible_person":
            case "department":
            case "contact_person":
                return fieldLength != null && fieldLength > 0 ?
                        "VARCHAR(" + fieldLength + ")" : "VARCHAR(255)";

            case "multi_text":
            case "description":
            case "checkbox":
            case "date_range":
            case "time_switch":
            case "department_multi":
            case "contact_person_multi":
            case "table":
            case "image":
            case "attachment":
                return "TEXT";

            case "number":
                // 默认支持小数，10位整数，2位小数
                return "NUMERIC(12,2)";

            case "radio":
                return "VARCHAR(100)";

            case "date":
                // PostgreSQL推荐使用TIMESTAMP WITH TIME ZONE
                return "TIMESTAMP WITH TIME ZONE";

            default:
                log.warn("未知的控件类型: {}, 使用默认数据类型", controlType);
                return "VARCHAR(255)";
        }
    }

    /**
     * 创建主表
     */
    private void createMainTable(String mainTableName, DynamicFormConfigDTO configDTO) throws Exception {
        StringBuilder sql = new StringBuilder();
        sql.append("CREATE TABLE ").append(mainTableName).append(" (");

        // 添加主键字段
        sql.append("id BIGINT PRIMARY KEY, ");
        sql.append("create_by int8, ");
        sql.append("create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("update_by int8, ");
        sql.append("update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("del_flag INTEGER DEFAULT 0");

        // 添加主表控件字段
        List<FormControlConfigDTO> mainTableControls = configDTO.getControlConfigs().stream()
                .filter(control -> control.getMainTableField() != null && control.getMainTableField())
                .collect(Collectors.toList());

        for (FormControlConfigDTO control : mainTableControls) {
            sql.append(", ");
            sql.append(buildColumnDefinition(control));
        }

        sql.append(")");

        // 执行创建主表的SQL
        log.debug("创建主表SQL: {}", sql.toString());
        executeDDL(sql.toString());

        // 添加表注释
        if (StringUtils.hasText(configDTO.getFormDescription())) {
            String commentSql = "COMMENT ON TABLE " + mainTableName + " IS '" +
                    configDTO.getFormDescription().replace("'", "''") + "'";
            executeDDL(commentSql);
        }

        // 为字段添加注释
        addColumnComments(mainTableName, mainTableControls);
    }

    /**
     * 创建子表
     */
    private void createSubTables(String mainTableName, DynamicFormConfigDTO configDTO) throws Exception {
        if (CollectionUtils.isEmpty(configDTO.getSubTableConfigs())) {
            return;
        }

        for (DynamicFormConfigDTO.SubTableConfigDTO subTableConfig : configDTO.getSubTableConfigs()) {
            createSubTable(mainTableName, subTableConfig, configDTO);
        }
    }

    /**
     * 创建单个子表
     */
    private void createSubTable(String mainTableName, DynamicFormConfigDTO.SubTableConfigDTO subTableConfig,
                                DynamicFormConfigDTO configDTO) throws Exception {
        String subTableName = subTableConfig.getSubTableName();

        StringBuilder sql = new StringBuilder();
        sql.append("CREATE TABLE ").append(subTableName).append(" (");

        // 添加主键字段
        sql.append("id BIGINT PRIMARY KEY, ");
        sql.append("main_id BIGINT NOT NULL, ");
        sql.append("create_by int8, ");
        sql.append("create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("update_by int8, ");
        sql.append("update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("del_flag INTEGER DEFAULT 0");

        // 添加子表控件字段
        List<FormControlConfigDTO> subTableControls = configDTO.getControlConfigs().stream()
                .filter(control -> control.getMainTableField() != null && !control.getMainTableField()
                        && subTableName.equals(control.getSubTableName()))
                .collect(Collectors.toList());

        for (FormControlConfigDTO control : subTableControls) {
            sql.append(", ");
            sql.append(buildColumnDefinition(control));
        }

        // 使用逻辑外键，不创建实际的外键约束
        // sql.append(", CONSTRAINT fk_").append(subTableName).append("_main_id ")
        //        .append("FOREIGN KEY (main_id) REFERENCES ").append(mainTableName).append("(id) ON DELETE CASCADE");

        sql.append(")");

        // 执行创建子表的SQL
        log.debug("创建子表SQL: {}", sql.toString());
        executeDDL(sql.toString());

        // 添加索引以提高查询性能
        String indexSql = String.format("CREATE INDEX idx_%s_main_id ON %s (main_id)", subTableName, subTableName);
        log.debug("创建子表索引SQL: {}", indexSql);
        executeDDL(indexSql);

        // 添加表注释
        if (StringUtils.hasText(subTableConfig.getSubTableLabel())) {
            String commentSql = "COMMENT ON TABLE " + subTableName + " IS '" +
                    subTableConfig.getSubTableLabel().replace("'", "''") + "'";
            executeDDL(commentSql);
        }

        // 为字段添加注释
        addColumnComments(subTableName, subTableControls);
    }

    /**
     * 删除子表
     */
    private void dropSubTables(String mainTableName) throws Exception {
        // 查询所有以dyn_form开头的表
        List<String> dynamicTables = dynamicTableMapper.queryDynamicTables("dyn_form_%");

        for (String tableName : dynamicTables) {
            if (!tableName.equals(mainTableName)) {
                // 检查是否是该主表的子表（通过外键关系）
                List<Map<String, Object>> foreignKeys = dynamicTableMapper.queryTableForeignKeys(tableName);

                boolean isSubTable = foreignKeys.stream()
                        .anyMatch(fk -> mainTableName.equals(fk.get("foreign_table_name")));

                if (isSubTable) {
                    String dropSubTableSql = "DROP TABLE IF EXISTS " + tableName + " CASCADE";
                    executeDDL(dropSubTableSql);
                    log.info("删除子表成功: {}", tableName);
                }
            }
        }
    }

    /**
     * 构建字段定义SQL
     */
    private String buildColumnDefinition(FormControlConfigDTO control) {
        StringBuilder columnDef = new StringBuilder();

        columnDef.append(control.getFieldName()).append(" ");
        
        // 根据控件类型和配置生成数据类型
        String dataType = getPostgresDataTypeWithConfig(control);
        columnDef.append(dataType);

        // 是否必填
        if (control.getRequired() != null && control.getRequired()) {
            columnDef.append(" NOT NULL");
        }

        // 默认值
        if (StringUtils.hasText(control.getDefaultValue())) {
            columnDef.append(" DEFAULT '").append(control.getDefaultValue().replace("'", "''")).append("'");
        }

        return columnDef.toString();
    }

    /**
     * 根据控件配置获取PostgreSQL数据类型
     */
    private String getPostgresDataTypeWithConfig(FormControlConfigDTO control) {
        String controlType = control.getControlType().getCode();
        
        // 数字类型特殊处理
        if ("number".equals(controlType.toLowerCase()) && control.getNumberConfig() != null) {
            FormControlConfigDTO.NumberConfigDTO numberConfig = control.getNumberConfig();
            Integer integerDigits = numberConfig.getIntegerDigits() != null ? numberConfig.getIntegerDigits() : 10;
            Integer decimalDigits = numberConfig.getDecimalDigits() != null ? numberConfig.getDecimalDigits() : 2;
            
            if (decimalDigits > 0) {
                return String.format("NUMERIC(%d,%d)", integerDigits + decimalDigits, decimalDigits);
            } else {
                return String.format("NUMERIC(%d,0)", integerDigits);
            }
        }
        
        return getPostgresDataType(controlType, control.getFieldLength());
    }

    /**
     * 为字段添加注释
     */
    private void addColumnComments(String tableName, List<FormControlConfigDTO> controls) throws Exception {
        for (FormControlConfigDTO control : controls) {
            if (StringUtils.hasText(control.getLabel())) {
                String commentSql = "COMMENT ON COLUMN " + tableName + "." + control.getFieldName() +
                        " IS '" + control.getLabel().replace("'", "''") + "'";
                executeDDL(commentSql);
            }
        }
    }

    /**
     * 将Map转换为TableColumnInfo
     */
    private TableColumnInfo mapToTableColumnInfo(Map<String, Object> columnMap) {
        TableColumnInfo columnInfo = new TableColumnInfo();
        columnInfo.setColumnName((String) columnMap.get("column_name"));
        columnInfo.setDataType((String) columnMap.get("data_type"));
        columnInfo.setNullable("YES".equals(columnMap.get("is_nullable")));
        columnInfo.setDefaultValue((String) columnMap.get("column_default"));

        return columnInfo;
    }
} 