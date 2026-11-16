package com.sf.biz.model.vo.contract;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.bo.NodeChangeFieldDiff;
import com.sf.biz.model.dto.contract.ProofFileDTO;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeChangeActionEnum;
import com.sf.biz.model.enums.NodeChangeApprovalStatusEnum;
import com.sf.biz.model.enums.NodeChangeProcessSourceEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 合同节点变更记录VO（只读历史，含合同冗余信息与变更明细）
 */
@Schema(description = "合同节点变更记录VO")
@Data
@NoArgsConstructor
public class ContractNodeChangeRecordVO {

    @Schema(description = "变更记录ID")
    private Long id;

    @Schema(description = "合同ID")
    private Long contractId;

    @Schema(description = "合同名称")
    private String contractName;

    @Schema(description = "合同编号")
    private String contractNumber;

    @Schema(description = "合同标的ID")
    private Long contractSubjectId;

    @Schema(description = "合同标的描述")
    private String subjectContent;

    @Schema(description = "合同节点ID")
    private Long contractNodeId;

    @Schema(description = "节点名称")
    private String nodeName;

    @Schema(description = "项目合同类型：RECEIVABLE-收款合同，EXPENDITURE-付款合同")
    private ContractNatureEnum contractNature;

    @Schema(description = "变更动作类型：CONFIRM-确认完成，ADJUST-节点调整")
    private ContractNodeChangeActionEnum actionType;

    @Schema(description = "变更动作类型描述")
    private String actionTypeDesc;

    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
    @Schema(description = "变更前计划时间，格式 yyyy-MM-dd")
    private LocalDate beforePlannedDate;

    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
    @Schema(description = "变更后计划时间，格式 yyyy-MM-dd")
    private LocalDate afterPlannedDate;

    @Schema(description = "变更明细（变更前后值）")
    private List<NodeChangeFieldDiff> changeList;

    @Schema(description = "变更原因")
    private String changeReason;

    @Schema(description = "证明材料（收款节点变更计划时间时必填）")
    private List<ProofFileDTO> proofFiles;

    @Schema(description = "审批来源：NONE-无审批流程，OA-OA通用审批")
    private NodeChangeProcessSourceEnum processSource;

    @Schema(description = "审批流程实例ID；本期为空")
    private Long processId;

    @Schema(description = "审批状态：NOT_REQUIRED-无需审批，PENDING/APPROVED/REJECTED")
    private NodeChangeApprovalStatusEnum approvalStatus;

    @Schema(description = "审批意见；本期为空")
    private String approvalOpinion;

    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @Schema(description = "变更时间")
    private LocalDateTime createdAt;

    @Schema(description = "变更人ID")
    private Long createdBy;

    @Schema(description = "变更人姓名")
    private String createdByName;
}
