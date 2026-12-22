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
 * 待确认节点收款单VO
 * <p>
 * 用于「确认收款」弹窗展示：列出某合同节点下处于待确认（PENDING_CONFIRM）状态的收款单，
 * 供管理人员逐条确认（上传确认凭证）。
 * </p>
 *
 * @since 2026-12-19
 */
@Data
@Schema(description = "待确认节点收款单VO")
public class ContractNodeReceiptPendingVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点收款单ID
     */
    @Schema(description = "节点收款单ID")
    private Long receiptId;

    /**
     * 收款金额（万元）
     */
    @Schema(description = "收款金额，单位：万元")
    private BigDecimal receiptAmount;

    /**
     * 收款日期
     */
    @Schema(description = "收款日期")
    private LocalDate receiptDate;

    /**
     * 付款单位
     */
    @Schema(description = "付款单位")
    private String payerUnit;

    /**
     * 收款描述
     */
    @Schema(description = "收款描述")
    private String receiptDescription;

    /**
     * 来源：MARKET-市场部直接登记，LEADER_REQUEST-负责人发起请款
     */
    @Schema(description = "来源：MARKET-市场部直接登记，LEADER_REQUEST-负责人发起请款")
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
     * 请款凭证附件
     */
    @Schema(description = "请款凭证附件")
    private List<ProofFileDTO> attachments;
}
