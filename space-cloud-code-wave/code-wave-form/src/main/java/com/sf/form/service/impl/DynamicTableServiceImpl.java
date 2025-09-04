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
            // TODO: 后续版本实现表结构同步逻辑
            // 1. 比较新旧配置，找出需要添加的字段
            // 2. 比较新旧配置，找出需要删除的字段
            // 3. 比较新旧配置，找出需要修改的字段
            // 4. 执行对应的ALTER TABLE语句

            log.warn("表结构同步功能暂未实现，请删除表后重新创建");
            throw new InvalidParamException("表结构同步功能暂未实现");

        } catch (Exception e) {
            log.error("同步表结构失败: {}", mainTableName, e);
            throw new Exception("同步表结构失败: " + e.getMessage(), e);
        }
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
                return "TEXT";

            case "number":
                // PostgreSQL支持更精确的数值类型
                return "INTEGER";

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
        sql.append("create_by VARCHAR(32), ");
        sql.append("create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("update_by VARCHAR(32), ");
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
        sql.append("create_by VARCHAR(32), ");
        sql.append("create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("update_by VARCHAR(32), ");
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

        // 添加外键约束
        sql.append(", CONSTRAINT fk_").append(subTableName).append("_main_id ")
                .append("FOREIGN KEY (main_id) REFERENCES ").append(mainTableName).append("(id) ON DELETE CASCADE");

        sql.append(")");

        // 执行创建子表的SQL
        log.debug("创建子表SQL: {}", sql.toString());
        executeDDL(sql.toString());

        // 添加表注释
        if (StringUtils.hasText(subTableConfig.getSubTableLabel())) {
            String commentSql = "COMMENT ON TABLE " + subTableName + " IS '" +
                    subTableConfig.getSubTableLabel().replace("'", "''") + "'";
            executeDDL(commentSql);
        }

        // 为字段添加注释
        addColumnComments(subTableName, subTableControls);

        // 创建索引
        String indexSql = "CREATE INDEX idx_" + subTableName + "_main_id ON " + subTableName + "(main_id)";
        executeDDL(indexSql);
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
        columnDef.append(getPostgresDataType(control.getControlType().getCode(), control.getFieldLength()));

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