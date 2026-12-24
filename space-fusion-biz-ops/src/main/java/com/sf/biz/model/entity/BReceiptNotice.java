package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.biz.model.enums.NodeReceiptConfirmStatusEnum;
import com.sf.biz.model.enums.NodeReceiptSourceEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 * 到款通知单（收款节点到款实绩登记）
 * </p>
 * <p>
 * 收款侧统一收款单据后，本实体与 {@link BContractNodeReceipt} 共用同一张表
 * （{@code b_contract_node_receipt}），仅代表 {@code source_type = 'MARKET'} 的
 * 「市场部直接登记」来源：登记即已确认，确认金额足额节点含税金额时节点随即置为完成状态（已结清）。
 * </p>
 *
 * @since 2026-11-13
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_contract_node_receipt")
public class BReceiptNotice extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 所属项目ID（由合同标的带出，冗余存储便于统计）
     */
    private Long projectId;

    /**
     * 合同ID（必须为项目收款合同）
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
     * 到款金额（万元）
     */
    private BigDecimal receiptAmount;

    /**
     * 到款日期
     */
    private LocalDate receiptDate;

    /**
     * 付款单位
     */
    private String payerUnit;

    /**
     * 到款描述
     */
    private String receiptDescription;

    /**
     * 来源：固定为 MARKET（市场部直接登记）
     */
    private NodeReceiptSourceEnum sourceType;

    /**
     * 确认状态：市场部登记即 CONFIRMED
     */
    private NodeReceiptConfirmStatusEnum confirmStatus;

    /**
     * 确认人ID（市场部登记即登记人）
     */
    private Long confirmUserId;

    /**
     * 确认时间（市场部登记即登记时间）
     */
    private LocalDateTime confirmTime;

}
