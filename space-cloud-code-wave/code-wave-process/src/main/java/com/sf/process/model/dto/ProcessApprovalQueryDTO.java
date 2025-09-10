package com.sf.process.model.dto;

import com.sf.process.model.enums.ProcessBusTypeEnum;
import com.sf.process.model.enums.ProcessApprovalStatusEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 流程审批查询DTO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessApprovalQueryDTO {

    /**
     * 业务类型
     */
    private ProcessBusTypeEnum busType;

    /**
     * 关联业务ID
     */
    private Long refId;

    /**
     * 流程实例ID
     */
    private String processInstanceId;

    /**
     * 审批状态列表
     */
    private List<ProcessApprovalStatusEnum> statusList;

    /**
     * 创建人ID
     */
    private Long createBy;

    /**
     * 创建开始时间
     */
    private LocalDateTime createStartTime;

    /**
     * 创建结束时间
     */
    private LocalDateTime createEndTime;

    /**
     * 更新开始时间
     */
    private LocalDateTime updateStartTime;

    /**
     * 更新结束时间
     */
    private LocalDateTime updateEndTime;

    /**
     * 紧急程度
     */
    private Integer urgencyLevel;

    /**
     * 关键字搜索（可搜索申请理由、流程数据等）
     */
    private String keyword;

    /**
     * 我的申请（只查询当前用户创建的）
     */
    private Boolean myApplication;

    /**
     * 我的待办（只查询分配给当前用户的任务）
     */
    private Boolean myTasks;

    /**
     * 我参与的（查询我参与过的流程）
     */
    private Boolean myInvolve;

    /**
     * 分页参数 - 页码
     */
    private Integer pageNum = 1;

    /**
     * 分页参数 - 页大小
     */
    private Integer pageSize = 20;

    /**
     * 排序字段
     */
    private String orderBy = "create_at";

    /**
     * 排序方向（asc/desc）
     */
    private String orderDirection = "desc";
} 