package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sf.biz.model.enums.ContractNodeStatusEnum;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 合同节点信息表
 * </p>
 *
 * @author Wh
 * @since 2025-09-17
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_contract_nodes")
public class RContractNodes implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联的合同ID (外键)
     */
    private Long contractId;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 计划时间
     */
    private LocalDate plannedDate;

    /**
     * 节点金额（含税）
     */
    private BigDecimal nodeAmountIncludingTax;

    /**
     * 实际完成时间
     */
    private LocalDate actualCompletionDate;

    /**
     * 是否完成节点发票
     */
    private Boolean completeNodeInvoice;

    /**
     * 确认节点金额（含税）
     */
    private BigDecimal validNodeAmountIncludingTax;

    /**
     * 节点收/支时间
     */
    private LocalDate paymentDate;

    /**
     * 节点状态（未完成/已完成且待收款/已完成且待付款/预收/应收/预付/应付/已完成且已结清）
     */
    private ContractNodeStatusEnum nodeStatus;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;
}
