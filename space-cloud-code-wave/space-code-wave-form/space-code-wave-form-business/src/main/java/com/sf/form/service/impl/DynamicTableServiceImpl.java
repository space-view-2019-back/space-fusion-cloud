package com.sf.form.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.dao.mapper.DynamicTableMapper;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.dto.FormControlConfigDTO;
import com.sf.form.model.enums.FormControlType;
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

        // 获取旧配置中的主表字段（非表格控件，非已删除字段）
        List<FormControlConfigDTO> oldMainControls = oldConfigDTO.getControlConfigs().stream()
                .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                .collect(Collectors.toList());

        // 获取新配置中的主表字段（非表格控件，非已删除字段）
        List<FormControlConfigDTO> newMainControls = newConfigDTO.getControlConfigs().stream()
                .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                .collect(Collectors.toList());

        // 比较字段变化并生成DDL
        compareAndAlterTableFields(mainTableName, oldMainControls, newMainControls);
    }

    /**
     * 同步子表结构
     * 现在从表格控件配置中同步子表结构
     */
    private void syncSubTableStructure(String mainTableName, DynamicFormConfigDTO oldConfigDTO,
                                       DynamicFormConfigDTO newConfigDTO) throws Exception {
        log.debug("开始同步子表结构");
        
        // 验证表格嵌套，确保子表内不包含表格控件
        validateSubTableNesting(newConfigDTO);

        // 处理旧表格控件配置
        Map<String, List<FormControlConfigDTO>> oldSubTables = new HashMap<>();
        if (!CollectionUtils.isEmpty(oldConfigDTO.getControlConfigs())) {
            for (FormControlConfigDTO control : oldConfigDTO.getControlConfigs()) {
                if (FormControlType.TABLE.equals(control.getControlType()) && 
                    control.getTableConfig() != null) {
                    String subTableName = control.getTableConfig().getTableName();
                    List<FormControlConfigDTO> subControls = control.getTableConfig().getControls();
                    if (subControls != null) {
                        // 只过滤掉子表中的表格控件，防止表格嵌套，不过滤已删除字段
                        List<FormControlConfigDTO> filteredSubControls = subControls.stream()
                                .filter(subControl -> !FormControlType.TABLE.equals(subControl.getControlType()))
                                .collect(Collectors.toList());
                        oldSubTables.put(subTableName, filteredSubControls);
                    }
                }
            }
        }

        // 处理新表格控件配置
        Map<String, List<FormControlConfigDTO>> newSubTables = new HashMap<>();
        if (!CollectionUtils.isEmpty(newConfigDTO.getControlConfigs())) {
            for (FormControlConfigDTO control : newConfigDTO.getControlConfigs()) {
                if (FormControlType.TABLE.equals(control.getControlType()) && 
                    control.getTableConfig() != null) {
                    String subTableName = control.getTableConfig().getTableName();
                    List<FormControlConfigDTO> subControls = control.getTableConfig().getControls();
                    if (subControls != null) {
                        // 只过滤掉子表中的表格控件，防止表格嵌套，不过滤已删除字段
                        List<FormControlConfigDTO> filteredSubControls = subControls.stream()
                                .filter(subControl -> !FormControlType.TABLE.equals(subControl.getControlType()))
                                .collect(Collectors.toList());
                        newSubTables.put(subTableName, filteredSubControls);
                    }
                }
            }
        }

        // 处理删除的子表：不允许直接删除子表配置，只允许逻辑删除
        for (String oldSubTableName : oldSubTables.keySet()) {
            if (!newSubTables.containsKey(oldSubTableName)) {
                // ❌ 不允许直接删除子表配置，必须使用逻辑删除
                throw new InvalidParamException("不允许直接删除子表配置，请使用逻辑删除（deleted=true）来标记删除。子表: " + oldSubTableName);
            }
        }

        // 处理新增的子表
        for (Map.Entry<String, List<FormControlConfigDTO>> entry : newSubTables.entrySet()) {
            String subTableName = entry.getKey();
            if (!oldSubTables.containsKey(subTableName)) {
                // 找到表格控件配置
                FormControlConfigDTO tableControl = newConfigDTO.getControlConfigs().stream()
                        .filter(control -> FormControlType.TABLE.equals(control.getControlType()) && 
                                control.getTableConfig() != null && 
                                subTableName.equals(control.getTableConfig().getTableName()))
                        .findFirst()
                        .orElse(null);
                if (tableControl != null) {
                    // 检查是否有人试图直接新增已删除的子表
                    if (Boolean.TRUE.equals(tableControl.getDeleted())) {
                        throw new InvalidParamException("不允许直接新增删除子表配置，子表: " + subTableName);
                    }
                    log.info("创建新子表: {}", subTableName);
                    createSubTableFromTableControl(mainTableName, tableControl, newConfigDTO);
                }
            } else {
                // 同步现有子表的字段变化
                compareAndAlterTableFields(subTableName, oldSubTables.get(subTableName), entry.getValue());
            }
        }
    }

    /**
     * 验证子表嵌套，确保子表内不包含表格控件
     */
    private void validateSubTableNesting(DynamicFormConfigDTO configDTO) throws Exception {
        if (CollectionUtils.isEmpty(configDTO.getControlConfigs())) {
            return;
        }
        
        for (FormControlConfigDTO control : configDTO.getControlConfigs()) {
            // 检查是否为表格控件
            if (FormControlType.TABLE.equals(control.getControlType()) && 
                control.getTableConfig() != null && 
                !CollectionUtils.isEmpty(control.getTableConfig().getControls())) {
                
                // 检查表格控件内是否包含其他表格控件
                for (FormControlConfigDTO subControl : control.getTableConfig().getControls()) {
                    if (FormControlType.TABLE.equals(subControl.getControlType())) {
                        String errorMsg = String.format("子表内不允许嵌套表格控件。表格控件 '%s' 内的子表包含了表格控件 '%s'，请修改表单配置。", 
                                control.getLabel(), subControl.getLabel());
                        log.error(errorMsg);
                        throw new InvalidParamException(errorMsg);
                    }
                }
            }
        }
    }

    /**
     * 比较字段变化并执行ALTER TABLE语句
     * 注意：逻辑删除的字段不会被物理删除，只有真正从配置中移除的字段才会被物理删除
     */
    private void compareAndAlterTableFields(String tableName, List<FormControlConfigDTO> oldControls,
                                            List<FormControlConfigDTO> newControls) throws Exception {
        log.debug("比较表 {} 的字段变化", tableName);

        // 建立旧字段映射（包含所有字段，不论是否被逻辑删除）
        Map<String, FormControlConfigDTO> oldFieldMap = oldControls.stream()
                .collect(Collectors.toMap(FormControlConfigDTO::getFieldName, control -> control));

        // 建立新字段映射（包含所有字段，不论是否被逻辑删除）
        Map<String, FormControlConfigDTO> newFieldMap = newControls.stream()
                .collect(Collectors.toMap(FormControlConfigDTO::getFieldName, control -> control));

        // 1. 找出新增字段（新配置中有，旧配置中没有的字段）
        for (FormControlConfigDTO newControl : newControls) {
            if (!oldFieldMap.containsKey(newControl.getFieldName())) {
                if(Boolean.TRUE.equals(newControl.getDeleted())){
                    throw new InvalidParamException("不允许直接新增删除字段配置，字段: " + newControl.getFieldName());
                }
                log.info("新增字段: {}.{}", tableName, newControl.getFieldName());
                addTableColumn(tableName, newControl);
            }
        }

        // 2. 字段删除处理：不允许直接删除控件配置，只允许逻辑删除
        for (FormControlConfigDTO oldControl : oldControls) {
            if (!newFieldMap.containsKey(oldControl.getFieldName())) {
                // ❌ 不允许直接删除控件配置，必须使用逻辑删除
                throw new InvalidParamException("不允许直接删除控件配置，请使用逻辑删除（deleted=true）来标记删除。字段: " + oldControl.getFieldName());
            }
        }

        // 3. 找出修改字段（字段名相同但类型、长度等属性变化）
        // 注意：逻辑删除状态的变化不需要修改物理表结构
        for (FormControlConfigDTO newControl : newControls) {
            FormControlConfigDTO oldControl = oldFieldMap.get(newControl.getFieldName());
            if (Boolean.FALSE.equals(newControl.getDeleted())
                    && oldControl != null
                    && isFieldStructureChanged(oldControl, newControl)) {
                log.info("修改字段结构: {}.{}", tableName, newControl.getFieldName());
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

        // 移除必填约束的设置，现在由数据校验处理
        // 移除默认值的设置，现在在插入时从元数据获取

        // 更新字段注释
        if (StringUtils.hasText(newControl.getLabel())) {
            String commentSql = String.format("COMMENT ON COLUMN %s.%s IS '%s'",
                    tableName, fieldName, newControl.getLabel());
            log.debug("更新字段注释SQL: {}", commentSql);
            executeDDL(commentSql);
        }
    }

    // 注意：删除了 handleDefaultValueChange 方法
    // 原因：现在默认值在插入数据时从元数据获取，不在表结构中设置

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

    /**
     * 判断字段结构是否发生变化
     * 只比较影响物理表结构的属性变化，不包括逻辑删除状态变化
     */
    private boolean isFieldStructureChanged(FormControlConfigDTO oldControl, FormControlConfigDTO newControl) {
        // 比较控件类型（影响字段数据类型）
        if (!oldControl.getControlType().equals(newControl.getControlType())) {
            return true;
        }

        // 比较字段长度（影响字段数据类型）
        Integer oldLength = oldControl.getFieldLength();
        Integer newLength = newControl.getFieldLength();
        if (!Objects.equals(oldLength, newLength)) {
            return true;
        }

        // 比较数字精度配置（影响NUMERIC类型的精度和小数位数）
        if (!Objects.equals(oldControl.getNumberConfig(), newControl.getNumberConfig())) {
            return true;
        }

        // 比较标签（影响字段注释）
        if (!Objects.equals(oldControl.getLabel(), newControl.getLabel())) {
            return true;
        }

        // 注意：不比较以下属性，因为它们不影响物理表结构：
        // - deleted（逻辑删除标记）
        // - required（必填属性，现在由数据校验处理）
        // - visible（显示属性）
        // - defaultValue（默认值，现在在插入时处理）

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

        // 将字符串转换为枚举
        FormControlType type = FormControlType.getByCode(controlType);
        if (type == null) {
            log.warn("未知的控件类型: {}, 使用默认数据类型", controlType);
            return "VARCHAR(255)";
        }

        return getPostgresDataType(type, fieldLength);
    }

    /**
     * 根据控件类型枚举获取PostgreSQL数据类型
     */
    public String getPostgresDataType(FormControlType controlType, Integer fieldLength) {
        if (controlType == null) {
            return "VARCHAR(255)";
        }

        // 控件类型到PostgreSQL数据类型的映射
        switch (controlType) {
            case SINGLE_TEXT:
            case PHONE:
            case RESPONSIBLE_PERSON:
            case DEPARTMENT:
            case CONTACT_PERSON:
                return fieldLength != null && fieldLength > 0 ?
                        "VARCHAR(" + fieldLength + ")" : "VARCHAR(255)";

            case MULTI_TEXT:
            case DESCRIPTION:
            case CHECKBOX:
            case DROPDOWN_MULTI:
            case DATE_RANGE:
            case DEPARTMENT_MULTI:
            case CONTACT_PERSON_MULTI:
            case TABLE:
            case IMAGE:
            case ATTACHMENT:
                return "TEXT";

            case NUMBER:
                // 默认支持小数，10位整数，2位小数
                return "NUMERIC(12,2)";

            case RADIO:
            case DROPDOWN_SINGLE:
                return "VARCHAR(100)";

            case DATE:
                return "TIMESTAMP(6)";

            case TITLE:
                return "VARCHAR(100)";
            case CUSTOM_TABLE:
                return "TEXT";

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
        sql.append("user_id int8 NOT NULL, ");
        sql.append("create_by int8, ");
        sql.append("create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("update_by int8, ");
        sql.append("update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("del_flag INTEGER DEFAULT 0, ");
        // 开启流程的流程id
        sql.append("process_id int8,");
        // 旧流程审批记录
        sql.append("old_process_record TEXT,");
        // 数据来源
        sql.append("data_source VARCHAR(100)");

        // 添加主表控件字段（非表格控件）
        List<FormControlConfigDTO> mainTableControls = configDTO.getControlConfigs().stream()
                .filter(control -> !FormControlType.TABLE.equals(control.getControlType()) && !control.getDeleted())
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
     * 现在从表格控件配置中创建子表
     */
    private void createSubTables(String mainTableName, DynamicFormConfigDTO configDTO) throws Exception {
        if (CollectionUtils.isEmpty(configDTO.getControlConfigs())) {
            return;
        }

        // 遍历所有控件，找到表格类型控件并创建子表
        for (FormControlConfigDTO control : configDTO.getControlConfigs()) {
            if (FormControlType.TABLE.equals(control.getControlType()) && 
                control.getTableConfig() != null && 
                !control.getDeleted()) {
                createSubTableFromTableControl(mainTableName, control, configDTO);
            }
        }
    }

    /**
     * 从表格控件创建子表
     */
    private void createSubTableFromTableControl(String mainTableName, FormControlConfigDTO tableControl,
                                               DynamicFormConfigDTO configDTO) throws Exception {
        FormControlConfigDTO.TableConfigDTO tableConfig = tableControl.getTableConfig();
        String subTableName = tableConfig.getTableName();

        StringBuilder sql = new StringBuilder();
        sql.append("CREATE TABLE ").append(subTableName).append(" (");

        // 添加主键字段
        sql.append("id BIGINT PRIMARY KEY, ");
        sql.append("user_id int8 NOT NULL, ");
        sql.append("main_id BIGINT NOT NULL, ");
        sql.append("create_by int8, ");
        sql.append("create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("update_by int8, ");
        sql.append("update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ");
        sql.append("del_flag INTEGER DEFAULT 0");

        // 添加表格控件字段（过滤掉嵌套的表格控件）
        if (!CollectionUtils.isEmpty(tableConfig.getControls())) {
            for (FormControlConfigDTO control : tableConfig.getControls()) {
                // 跳过表格控件，防止表格嵌套
                if (FormControlType.TABLE.equals(control.getControlType())) {
                    log.warn("跳过子表中的表格控件: {}，防止表格嵌套", control.getLabel());
                    continue;
                }
                sql.append(", ");
                sql.append(buildColumnDefinition(control));
            }
        }

        sql.append(")");

        // 执行创建子表的SQL
        log.debug("创建子表SQL: {}", sql.toString());
        executeDDL(sql.toString());

        // 添加索引以提高查询性能
        String indexSql = String.format("CREATE INDEX idx_%s_main_id ON %s (main_id)", subTableName, subTableName);
        log.debug("创建子表索引SQL: {}", indexSql);
        executeDDL(indexSql);

        // 添加表注释
        if (StringUtils.hasText(tableConfig.getTableLabel())) {
            String commentSql = "COMMENT ON TABLE " + subTableName + " IS '" +
                    tableConfig.getTableLabel().replace("'", "''") + "'";
            executeDDL(commentSql);
        }

        // 为字段添加注释（过滤掉嵌套的表格控件）
        if (!CollectionUtils.isEmpty(tableConfig.getControls())) {
            List<FormControlConfigDTO> filteredControls = tableConfig.getControls().stream()
                    .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                    .collect(Collectors.toList());
            addColumnComments(subTableName, filteredControls);
        }
    }

    /**
     * 创建单个子表（保留原方法以兼容旧代码，但暂时禁用）
     */
    private void createSubTable(String mainTableName, Object subTableConfig,
                                DynamicFormConfigDTO configDTO) throws Exception {
        // 暂时禁用旧方法，使用新的表格控件方式
        log.warn("旧的子表创建方法已禁用，请使用表格控件方式");
        throw new InvalidParamException("旧的子表创建方法已禁用");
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
     * 注意：不再根据required设置NOT NULL约束，而是交由数据校验处理
     * 不再在表定义中设置默认值，而是在插入时从元数据获取
     */
    private String buildColumnDefinition(FormControlConfigDTO control) {
        StringBuilder columnDef = new StringBuilder();

        columnDef.append(control.getFieldName()).append(" ");
        
        // 根据控件类型和配置生成数据类型
        String dataType = getPostgresDataTypeWithConfig(control);
        columnDef.append(dataType);

        // 移除NOT NULL约束的设置，交由数据校验处理
        // 移除默认值的设置，在插入数据时从元数据中获取

        return columnDef.toString();
    }

    /**
     * 根据控件配置获取PostgreSQL数据类型
     */
    private String getPostgresDataTypeWithConfig(FormControlConfigDTO control) {
        FormControlType controlType = control.getControlType();
        
        // 数字类型特殊处理
        if (FormControlType.NUMBER.equals(controlType) && control.getNumberConfig() != null) {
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