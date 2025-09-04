package com.sf.form.model.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 动态数据插入DTO
 * 用于接收主表和子表数据的插入请求
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
public class DynamicDataInsertDTO {

    /**
     * 主表数据
     * key为字段名，value为字段值
     */
    @NotNull(message = "主表数据不能为空")
    private Map<String, Object> mainData;

    /**
     * 子表数据列表
     * 每个Map代表一条子表记录
     * key为子表名称，value为该子表的数据列表
     */
    private Map<String, List<Map<String, Object>>> subDataList;

    /**
     * 操作人ID（可选）
     */
    private String operatorId;

    /**
     * 操作说明（可选）
     */
    private String operationDesc;
} 