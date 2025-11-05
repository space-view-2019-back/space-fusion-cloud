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
    private Long operatorId;

    /**
     * 操作人名称
     */
    private String operatorName;


    /**
     * 钉钉流程节点配置列表（启动审批流程时使用）
     * 用于指定审批流程的节点配置，所有节点都在同一层级
     * 当提供此配置时，系统会根据配置启动对应的审批流程
     */
    private List<DingTalkProcessNodeSubmitDTO> processNodeConfigList;

    /**
     * 自定义流程ID（非必填）
     * 用于指定自定义流程ID，当提供此配置时，系统生成的流程id为此id
     */
    private Long customProcessId;
} 