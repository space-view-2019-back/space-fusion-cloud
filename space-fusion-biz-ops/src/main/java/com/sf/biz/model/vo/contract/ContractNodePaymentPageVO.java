package com.sf.biz.model.vo.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 节点付款明细分页列表VO
 * <p>
 * 一行 = 一张节点付款单（{@code b_appropriation_request}），
 * 含所属项目 / 合同 / 合同标的 / 节点信息与付款单自身信息。
 * </p>
 *
 * @since 2026-12-21
 */
@Data
@Schema(description = "节点付款明细分页列表VO")
public class ContractNodePaymentPageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 付款单ID
     */
    @Schema(description = "付款单ID")
    private Long paymentId;

    /**
     * 合同ID
     */
    @Schema(description = "合同ID")
    private Long contractId;

    /**
     * 合同名称
     */
    @Schema(description = "合同名称")
    private String contractName;

    /**
     * 合同标的ID
     */
    @Schema(description = "合同标的ID")
    private Long contractSubjectId;

    /**
     * 合同标的内容
     */
    @Schema(description = "合同标的内容")
    private String subjectContent;

    /**
     * 合同节点ID
     */
    @Schema(description = "合同节点ID")
    private Long contractNodeId;

    /**
     * 节点名称
     */
    @Schema(description = "节点名称")
    private String nodeName;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long projectId;

    /**
     * 项目名称
     */
    @Schema(description = "项目名称")
    private String projectName;

    /**
     * 付款金额（万元）
     */
    @Schema(description = "付款金额（万元）")
    private BigDecimal paymentAmount;

    /**
     * 付款日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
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
     * 付款单来源：MARKET-登记即已确认，LEADER_REQUEST-负责人发起付款
     */
    @Schema(description = "付款单来源：MARKET-登记即已确认，LEADER_REQUEST-负责人发起付款")
    private String sourceType;

    /**
     * 付款单来源中文描述
     */
    @Schema(description = "付款单来源中文描述")
    private String sourceTypeDesc;

    /**
     * 确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认
     */
    @Schema(description = "确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认")
    private String confirmStatus;

    /**
     * 确认状态中文描述
     */
    @Schema(description = "确认状态中文描述")
    private String confirmStatusDesc;

    /**
     * 确认人ID
     */
    @Schema(description = "确认人ID")
    private Long confirmUserId;

    /**
     * 确认人姓名
     */
    @Schema(description = "确认人姓名")
    private String confirmUserName;

    /**
     * 确认时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "确认时间")
    private LocalDateTime confirmTime;

    /**
     * 登记人ID（创建人）
     */
    @Schema(description = "登记人ID")
    private Long createdBy;

    /**
     * 登记人姓名（创建人）
     */
    @Schema(description = "登记人姓名")
    private String createdByName;

    /**
     * 登记时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "登记时间")
    private LocalDateTime createdAt;
}
