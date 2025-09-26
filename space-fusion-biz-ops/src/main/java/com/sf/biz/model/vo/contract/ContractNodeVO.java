package com.sf.biz.model.vo.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 合同节点信息VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeVO {

    /**
     * 节点主键ID
     */
    private Long id;

    /**
     * 关联的合同ID
     */
    private Long contractId;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 计划时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate plannedDate;


    /**
     * 实际完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate actualCompletionDate;

    /**
     * 是否完成节点发票
     */
    private Boolean completeNodeInvoice;

    /**
     * 节点金额（含税）
     */
    private BigDecimal nodeAmountIncludingTax;

    /**
     * 确认节点金额（含税）
     */
    private BigDecimal validNodeAmountIncludingTax;

    /**
     * 节点收/支时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate paymentDate;

    /**
     * 节点状态
     */
    private ContractNodeStatusEnum nodeStatus;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 创建人姓名
     */
    private String createdByName;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;

    /**
     * 更新人姓名
     */
    private String updatedByName;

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
