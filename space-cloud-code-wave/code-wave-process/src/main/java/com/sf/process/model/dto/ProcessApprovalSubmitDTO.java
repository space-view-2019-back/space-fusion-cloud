package com.sf.process.model.dto;

import com.sf.process.model.enums.ProcessBusTypeEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;

/**
 * 流程审批提交DTO
 * 支持低代码表单的主表和子表数据提交
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessApprovalSubmitDTO {

    /**
     * 业务类型（必填）
     */
    @NotNull(message = "业务类型不能为空")
    private ProcessBusTypeEnum busType;

    /**
     * 关联业务ID（如表单ID，必填）
     */
    @NotNull(message = "关联业务ID不能为空")
    private Long refId;

    /**
     * 流程定义JSON（可选）
     * 包含审批流程的节点定义、审批人等信息
     * 注意：流程定义已经通过ProcessConvertController转换并存储在b_process_config中
     * 此字段保留用于向后兼容，实际启动流程时会根据refId查询流程配置
     */
    private String processDefinitionJson;

    /**
     * 主表数据（必填）
     * key: 字段名，value: 字段值
     */
    @NotEmpty(message = "主表数据不能为空")
    private Map<String, Object> mainTableData;

    /**
     * 子表数据（可选）
     * key: 子表名称，value: 子表数据列表
     * 每个子表数据是一个Map，key是字段名，value是字段值
     */
    private Map<String, List<Map<String, Object>>> subTableData;

    /**
     * 申请理由或备注（可选）
     */
    private String reason;

    /**
     * 紧急程度（可选）
     * 1-普通，2-紧急，3-非常紧急
     */
    private Integer urgencyLevel = 1;

    /**
     * 抄送人员ID列表（可选）
     */
    private List<Long> ccUserIds;

    /**
     * 自定义扩展参数（可选）
     * 用于存储业务特定的扩展信息
     */
    private Map<String, Object> extParams;

    /**
     * 是否草稿模式（可选，默认false）
     * true: 仅保存数据不启动流程
     * false: 保存数据并立即启动流程
     */
    private Boolean isDraft = false;

    /**
     * 定时启动时间（可选）
     * 如果设置了该时间，流程会在指定时间自动启动
     * 格式：yyyy-MM-dd HH:mm:ss
     */
    private String scheduledStartTime;
} 