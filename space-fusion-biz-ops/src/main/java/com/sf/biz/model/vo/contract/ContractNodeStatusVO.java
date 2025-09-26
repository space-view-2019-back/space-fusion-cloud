package com.sf.biz.model.vo.contract;

import com.sf.biz.model.enums.ContractNodeStatusEnum;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

/**
 * 合同节点状态计算结果VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeStatusVO {

    /**
     * 节点ID
     */
    private Long nodeId;

    /**
     * 计算出的节点状态
     */
    private ContractNodeStatusEnum nodeStatus;

    /**
     * 状态描述
     */
    private String statusDescription;

    /**
     * 待收款值（当状态为"待收回"时）
     */
    private BigDecimal pendingReceivableAmount;

    /**
     * 预收款值（当状态为"预收款"或"待开票、预收款"时）
     */
    private BigDecimal advanceReceivedAmount;

    /**
     * 待付款值（当状态为"待付款"时）
     */
    private BigDecimal pendingPaymentAmount;

    /**
     * 预付款值（当状态为"预付款"或"待收票、预付款"时）
     */
    private BigDecimal advancePaymentAmount;
}
