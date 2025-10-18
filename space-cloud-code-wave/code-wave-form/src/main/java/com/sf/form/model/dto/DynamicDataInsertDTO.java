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
     * 备注信息
     */
    private String remark;

    /**
     * 是否启动审批流程（可选，默认true）
     * true: 数据插入成功后启动审批流程
     * false: 仅插入数据，不启动审批流程
     */
    private Boolean enableApproval = true;

    /**
     * 申请理由或备注（启动审批流程时使用）
     */
    private String approvalReason;

    /**
     * 紧急程度（启动审批流程时使用）
     * 1-普通，2-紧急，3-非常紧急
     */
    private Integer urgencyLevel = 1;

    /**
     * 抄送人员ID列表（启动审批流程时使用）
     */
    private List<Long> ccUserIds;

    /**
     * 是否草稿模式（启动审批流程时使用）
     * true: 仅保存数据不启动流程
     * false: 保存数据并立即启动流程
     */
    private Boolean isDraft = false;

    /**
     * 钉钉流程节点配置列表（启动审批流程时使用）
     * 用于指定审批流程的节点配置，所有节点都在同一层级
     * 当提供此配置时，系统会根据配置启动对应的审批流程
     */
    private List<DingTalkProcessNodeSubmitDTO> processNodeConfigList;
} 