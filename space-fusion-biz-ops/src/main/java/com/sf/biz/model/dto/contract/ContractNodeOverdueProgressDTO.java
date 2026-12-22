package com.sf.biz.model.dto.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 合同节点逾期进展填报DTO
 * <p>字段集：合同节点ID、逾期原因、当期进展、目标完成计划。</p>
 * <p>填报前置条件：合同节点已逾期（计划时间早于当天且节点未完成），且当前登录人为该项目负责人。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@Schema(description = "合同节点逾期进展填报DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeOverdueProgressDTO {

    /**
     * 合同节点ID
     * <p>必填；待填报逾期进展的合同节点唯一标识</p>
     */
    @NotNull(message = "合同节点ID不能为空")
    @Schema(description = "合同节点ID，必填；待填报逾期进展的合同节点唯一标识", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeId;

    /**
     * 逾期原因
     * <p>必填；节点逾期的原因说明，最长 2000 字</p>
     */
    @NotBlank(message = "逾期原因不能为空")
    @Size(max = 2000, message = "逾期原因长度不能超过2000字符")
    @Schema(description = "逾期原因，必填；节点逾期的原因说明，最长2000字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String overdueReason;

    /**
     * 当期进展
     * <p>必填；本期的进展说明，最长 2000 字</p>
     */
    @NotBlank(message = "当期进展不能为空")
    @Size(max = 2000, message = "当期进展长度不能超过2000字符")
    @Schema(description = "当期进展，必填；本期的进展说明，最长2000字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String currentProgress;

    /**
     * 目标完成计划
     * <p>必填；目标完成安排的文本描述（不是完成时间），最长 2000 字</p>
     */
    @NotBlank(message = "目标完成计划不能为空")
    @Size(max = 2000, message = "目标完成计划长度不能超过2000字符")
    @Schema(description = "目标完成计划，必填；目标完成安排的文本描述（不是完成时间），最长2000字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String targetPlan;

}
