package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * <p>
 * 到款通知单（收款节点到款实绩登记）
 * </p>
 *
 * @since 2026-11-13
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_receipt_notice")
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

}
