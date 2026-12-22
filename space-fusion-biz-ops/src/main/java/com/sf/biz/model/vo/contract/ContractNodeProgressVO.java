package com.sf.biz.model.vo.contract;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 合同节点逾期进展填报记录VO
 * <p>单条历史填报记录，按填报时间倒序返回。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@Schema(description = "合同节点逾期进展填报记录VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeProgressVO {

    /**
     * 记录ID
     */
    @Schema(description = "记录ID")
    private Long id;

    /**
     * 合同节点ID
     */
    @Schema(description = "合同节点ID")
    private Long contractNodeId;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long projectId;

    /**
     * 节点名称快照
     */
    @Schema(description = "节点名称快照")
    private String nodeName;

    /**
     * 计划时间快照
     * <p>填报时的节点计划时间，即逾期判定基准</p>
     */
    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
    @Schema(description = "计划时间快照，格式 yyyy-MM-dd")
    private LocalDate plannedDate;

    /**
     * 逾期原因
     */
    @Schema(description = "逾期原因")
    private String overdueReason;

    /**
     * 当期进展
     */
    @Schema(description = "当期进展")
    private String currentProgress;

    /**
     * 目标完成计划
     */
    @Schema(description = "目标完成计划")
    private String targetPlan;

    /**
     * 填报时间
     */
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @Schema(description = "填报时间")
    private LocalDateTime createdAt;

    /**
     * 填报人ID
     */
    @Schema(description = "填报人ID")
    private Long createdBy;

    /**
     * 填报人姓名
     */
    @Schema(description = "填报人姓名")
    private String createdByName;

}
