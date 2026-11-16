package com.sf.biz.model.dto.contract;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BContractNodeChangeRecord;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeChangeActionEnum;
import com.sf.biz.model.enums.NodeChangeApprovalStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 合同节点变更记录分页查询DTO
 */
@Schema(description = "合同节点变更记录分页查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodeChangeRecordPageQueryDTO extends Page<BContractNodeChangeRecord> {

    /**
     * 变更记录主键ID
     */
    @Schema(description = "变更记录ID")
    private Long id;

    /**
     * 合同ID
     */
    @Schema(description = "合同ID")
    private Long contractId;

    /**
     * 合同标的ID
     */
    @Schema(description = "合同标的ID")
    private Long contractSubjectId;

    /**
     * 合同节点ID
     */
    @Schema(description = "合同节点ID")
    private Long contractNodeId;

    /**
     * 项目合同类型
     */
    @Schema(description = "项目合同类型：RECEIVABLE-收款合同，EXPENDITURE-付款合同")
    private ContractNatureEnum contractNature;

    /**
     * 变更动作类型
     */
    @Schema(description = "变更动作类型：CONFIRM-确认完成，ADJUST-节点调整")
    private ContractNodeChangeActionEnum actionType;

    /**
     * 审批状态
     */
    @Schema(description = "审批状态")
    private NodeChangeApprovalStatusEnum approvalStatus;

    /**
     * 变更人ID
     */
    @Schema(description = "变更人ID")
    private Long createdBy;

    /**
     * 变更时间起
     */
    @Schema(description = "变更时间起，格式 yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdStart;

    /**
     * 变更时间止
     */
    @Schema(description = "变更时间止，格式 yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdEnd;
}
