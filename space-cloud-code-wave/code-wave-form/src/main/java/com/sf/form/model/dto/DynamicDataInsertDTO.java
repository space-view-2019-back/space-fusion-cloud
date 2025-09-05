package com.sf.form.model.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;
import java.util.Map;

/**
 * 动态数据插入DTO
 * 用于提交表单数据，包含主表和子表的数据信息
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
@Accessors(chain = true)
public class DynamicDataInsertDTO {

    /**
     * 主表数据
     */
    private Map<String, Object> mainData;

    /**
     * 子表数据列表
     * Key: 子表名称
     * Value: 子表数据列表
     */
    private Map<String, List<Map<String, Object>>> subDataList;

    /**
     * 操作人ID
     */
    private String operatorId;

    /**
     * 是否启用后端联动处理
     * 默认为false，表示联动已在前端处理，后端只需保存数据
     */
    private Boolean enableBackendLinkage = false;

    /**
     * 备注信息
     */
    private String remark;
} 