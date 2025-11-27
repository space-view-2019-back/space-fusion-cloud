package com.sf.schedule.model.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 动态数据查询DTO
 * 用于接收分页查询的条件参数
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
public class DynamicDataQueryDTO {

    /**
     * 页码，默认为1
     */
    private Integer pageNum = 1;

    /**
     * 页大小，默认为10
     */
    private Integer pageSize = 10;

    /**
     * 查询条件
     * key为字段名，value为条件值或条件对象
     */
    private Map<String, Object> queryConditions;

    /**
     * 排序字段列表
     */
    private List<SortField> sortFields;

    /**
     * 是否包含子表数据
     */
    private Boolean includeSubTables = true;

    /**
     * 指定查询的子表名称列表
     * 如果为空，则查询所有子表
     */
    private List<String> subTableNames;

    /**
     * 高级查询条件
     * 支持复杂的条件组合，如 AND、OR 等
     */
    private List<QueryCondition> advancedConditions;

    /**
     * 用户ID
     * 不需要前端传递，当whetherUserData=true时自动设置为当前登录用户ID
     */
    private Long userId;

    /**
     * 是否查询用户数据
     * 当为true时，会自动设置userId为当前登录用户ID，并在查询条件中添加userId字段条件
     */
    private Boolean whetherUserData = true;

    /**
     * 排序字段
     */
    @Data
    public static class SortField {
        /**
         * 字段名
         */
        private String fieldName;

        /**
         * 排序方向：ASC/DESC
         */
        private String direction = "ASC";

        /**
         * 所属表名（主表可不填）
         */
        private String tableName;
    }

    /**
     * 查询条件
     */
    @Data
    public static class QueryCondition {
        /**
         * 字段名
         */
        private String fieldName;

        /**
         * 操作符：=, !=, >, <, >=, <=, LIKE, IN, BETWEEN
         */
        private String operator;

        /**
         * 条件值
         */
        private Object value;

        /**
         * 第二个值（用于BETWEEN操作）
         */
        private Object value2;

        /**
         * 逻辑连接符：AND, OR
         */
        private String logicOperator = "AND";

        /**
         * 所属表名（主表可不填）
         */
        private String tableName;

        /**
         * 分组编号（用于条件分组）
         */
        private Integer groupId;
    }
} 