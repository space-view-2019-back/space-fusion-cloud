package com.sf.biz.model.vo.contract;

import com.sf.biz.model.dto.contract.ProofFileDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 待确认节点付款单VO
 * <p>
 * 用于「确认付款」弹窗展示：列出某合同节点下处于待确认（PENDING_CONFIRM）状态的付款单，
 * 供管理人员逐条确认（上传确认凭证）。
 * </p>
 *
 * @since 2026-12-21
 */
@Data
@Schema(description = "待确认节点付款单VO")
public class ContractNodePaymentPendingVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点付款单ID
     */
    @Schema(description = "节点付款单ID")
    private Long paymentId;

    /**
     * 付款金额（万元）
     */
    @Schema(description = "付款金额，单位：万元")
    private BigDecimal paymentAmount;

    /**
     * 付款日期
     */
    @Schema(description = "付款日期")
    private LocalDate paymentDate;

    /**
     * 收款单位（对方单位）
     */
    @Schema(description = "收款单位（对方单位）")
    private String payeeUnit;

    /**
     * 发票类型
     */
    @Schema(description = "发票类型")
    private String invoiceType;

    /**
     * 税率（%）
     */
    @Schema(description = "税率（%）")
    private BigDecimal taxRate;

    /**
     * 付款描述
     */
    @Schema(description = "付款描述")
    private String paymentDescription;

    /**
     * 来源：MARKET-登记即已确认，LEADER_REQUEST-负责人发起付款
     */
    @Schema(description = "来源：MARKET-登记即已确认，LEADER_REQUEST-负责人发起付款")
    private String sourceType;

    /**
     * 发起人姓名
     */
    @Schema(description = "发起人姓名")
    private String initiateUserName;

    /**
     * 发起时间
     */
    @Schema(description = "发起时间")
    private LocalDateTime initiateTime;

    /**
     * 付款凭证附件
     */
    @Schema(description = "付款凭证附件")
    private List<ProofFileDTO> attachments;
}
