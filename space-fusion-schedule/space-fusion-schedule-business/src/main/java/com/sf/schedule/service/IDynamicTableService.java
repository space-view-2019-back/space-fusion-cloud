package com.sf.schedule.service;

import com.sf.schedule.model.dto.DynamicFormConfigDTO;

import java.util.List;

/**
 * 动态表生成器Service接口
 * 负责根据表单配置动态创建和管理PostgreSQL数据表
 *
 * @author CodeWave
 * @since 2024-01-01
 */
public interface IDynamicTableService {

    /**
     * 根据表单配置创建动态表
     * 包括主表和子表的创建
     *
     * @param mainTableName 主表名称
     * @param configDTO    表单配置
     * @throws Exception 创建表失败时抛出异常
     */
    void createTable(String mainTableName, DynamicFormConfigDTO configDTO) throws Exception;

    /**
     * 删除动态表
     * 删除主表和所有关联的子表
     *
     * @param mainTableName 主表名称
     * @throws Exception 删除表失败时抛出异常
     */
    void dropTable(String mainTableName) throws Exception;

    /**
     * 检查表是否存在
     *
     * @param tableName 表名
     * @return 是否存在
     */
    boolean tableExists(String tableName);

    /**
     * 获取表的所有字段信息
     *
     * @param tableName 表名
     * @return 字段信息列表
     */
    List<TableColumnInfo> getTableColumns(String tableName);

    /**
     * 同步表结构
     * 根据新的配置更新表结构（添加/删除字段）
     *
     * @param mainTableName 主表名称
     * @param oldConfigDTO  旧配置
     * @param newConfigDTO  新配置
     * @throws Exception 同步失败时抛出异常
     */
    void syncTableStructure(String mainTableName, DynamicFormConfigDTO oldConfigDTO, DynamicFormConfigDTO newConfigDTO) throws Exception;

    /**
     * 执行DDL语句
     *
     * @param sql DDL语句
     * @throws Exception 执行失败时抛出异常
     */
    void executeDDL(String sql) throws Exception;

    /**
     * 根据控件类型获取PostgreSQL数据类型
     *
     * @param controlType 控件类型
     * @param fieldLength 字段长度
     * @return PostgreSQL数据类型
     */
    String getPostgresDataType(String controlType, Integer fieldLength);

    /**
     * 表字段信息
     */
    class TableColumnInfo {
        private String columnName;      // 字段名
        private String dataType;        // 数据类型
        private boolean nullable;       // 是否可空
        private String defaultValue;    // 默认值
        private String comment;         // 注释

        // Getters and Setters
        public String getColumnName() { return columnName; }
        public void setColumnName(String columnName) { this.columnName = columnName; }
        public String getDataType() { return dataType; }
        public void setDataType(String dataType) { this.dataType = dataType; }
        public boolean isNullable() { return nullable; }
        public void setNullable(boolean nullable) { this.nullable = nullable; }
        public String getDefaultValue() { return defaultValue; }
        public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
    }
} 