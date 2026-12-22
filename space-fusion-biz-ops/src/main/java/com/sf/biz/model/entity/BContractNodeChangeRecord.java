package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeChangeActionEnum;
import com.sf.biz.model.enums.NodeChangeApprovalStatusEnum;
import com.sf.biz.model.enums.NodeChangeProcessSourceEnum;
import com.sf.biz.util.ServiceUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDate;

/**
 * <p>
 * 合同节点变更记录表（只读留痕，需求 §4.5.1.4 / F-CTR-12）
 * </p>
 * <p>
 * 每次合同节点变更（新增节点除外）写入一条记录，保存合同/节点标识、变更前后值、变更人、
 * 变更时间、证明材料（收款）、审批意见、确认/调整动作类型。历史记录只读可查。
 * </p>
 * <p>
 * 本期审批流未接入：approvalStatus 固定为 NOT_REQUIRED、processSource 固定为 NONE，
 * approvalOpinion 留空；后续接入审批只需填充上述字段，表结构无需调整。
 * </p>
 *
 * @since 2026-11-13
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_contract_node_change_record")
public class BContractNodeChangeRecord extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 合同ID
     */
    private Long contractId;

    /**
     * 合同标的ID
     */
    private Long contractSubjectId;

    /**
     * 合同节点ID（r_contracts_subject_nodes.id）
     */
    private Long contractNodeId;

    /**
     * 节点名称（变更后快照，便于历史展示）
     */
    private String nodeName;

    /**
     * 项目合同类型：RECEIVABLE-项目收款合同，EXPENDITURE-项目付款合同
     */
    private ContractNatureEnum contractNature;

    /**
     * 变更动作类型：CONFIRM-确认完成，ADJUST-节点调整
     */
    private ContractNodeChangeActionEnum actionType;

    /**
     * 变更前计划时间
     */
    private LocalDate beforePlannedDate;

    /**
     * 变更后计划时间
     */
    private LocalDate afterPlannedDate;

    /**
     * 变更明细（JSON 数组，元素为 NodeChangeFieldDiff）
     */
    private String changeData = ServiceUtil.EMPTY_ARRAY_JSON;

    /**
     * 变更原因
     * <p>节点信息已精简为名称/计划时间/金额/附件，当前不写入，预留</p>
     */
    private String changeReason;

    /**
     * 附件（JSON 数组，元素为 ProofFileDTO：fileName/fileUrl/fileSize）
     */
    private String proofFiles = ServiceUtil.EMPTY_ARRAY_JSON;

    /**
     * 审批来源：NONE-无审批流程（本期），OA-OA通用审批（预留）
     */
    private NodeChangeProcessSourceEnum processSource = NodeChangeProcessSourceEnum.NONE;

    /**
     * 审批流程实例ID（本期为空，审批接入后使用）
     */
    private Long processId;

    /**
     * 审批状态：NOT_REQUIRED-无需审批（本期），PENDING/APPROVED/REJECTED（预留）
     */
    private NodeChangeApprovalStatusEnum approvalStatus = NodeChangeApprovalStatusEnum.NOT_REQUIRED;

    /**
     * 审批意见（本期为空，审批接入后使用）
     */
    private String approvalOpinion;
}
