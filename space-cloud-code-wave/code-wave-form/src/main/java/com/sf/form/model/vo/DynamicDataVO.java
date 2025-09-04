package com.sf.form.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 动态数据VO
 * 用于返回动态表的查询结果数据
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
@Accessors(chain = true)
public class DynamicDataVO {

    /**
     * 主键ID
     */
    private String id;

    /**
     * 主表数据
     * key为字段名，value为字段值
     */
    private Map<String, Object> mainData;

    /**
     * 子表数据
     * key为子表名称，value为该子表的数据列表
     */
    private Map<String, List<Map<String, Object>>> subDataList;

    /**
     * 表单名称
     */
    private String formName;

    /**
     * 主表名称
     */
    private String mainTableName;

    /**
     * 创建人ID
     */
    private String createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人ID
     */
    private String updateBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 扩展信息（可选）
     */
    private Map<String, Object> extraInfo;
} 