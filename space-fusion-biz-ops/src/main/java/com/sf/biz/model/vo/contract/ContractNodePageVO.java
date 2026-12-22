package com.sf.biz.model.vo.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.biz.model.dto.contract.ProofFileDTO;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 合同节点分页列表VO
 * <p>
 * 含节点自身信息 + 所属合同/标的/项目信息 + 项目负责人（负责人即项目负责人）。
 * </p>
 *
 * @since 2026-12-18
 */
@Data
@Schema(description = "合同节点分页列表VO")
public class ContractNodePageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点ID
     */
    @Schema(description = "节点ID")
    private Long id;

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
     * 合同编号
     */
    @Schema(description = "合同编号")
    private String contractNumber;

    /**
     * 合同类型（决定节点是收款节点还是付款节点）
     */
    @Schema(description = "合同类型：RECEIVABLE-项目收款合同，EXPENDITURE-项目付款合同")
    private ContractNatureEnum contractNature;

    /**
     * 合同标的ID
     */
    @Schema(description = "合同标的ID")
    private Long contractSubjectId;

    /**
     * 标的内容
     */
    @Schema(description = "标的内容")
    private String subjectContent;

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
     * 项目负责人ID（节点负责人）
     */
    @Schema(description = "项目负责人ID，即节点负责人")
    private Long projectLeaderId;

    /**
     * 项目负责人姓名（节点负责人）
     */
    @Schema(description = "项目负责人姓名，即节点负责人")
    private String projectLeaderName;

    /**
     * 节点名称
     */
    @Schema(description = "节点名称")
    private String nodeName;

    /**
     * 计划时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "计划时间")
    private LocalDate plannedDate;

    /**
     * 是否逾期（以计划时间当天18:00为截止时刻，超过则逾期）
     */
    @Schema(description = "是否逾期")
    private Boolean overdue;

    /**
     * 节点金额（含税），单位：万元
     */
    @Schema(description = "节点金额（含税），单位：万元")
    private BigDecimal taxNodeAmount;

    /**
     * 节点确认金额（含税），单位：万元
     * <p>口径：仅统计「已确认」（CONFIRMED）的收款单，待确认单据不计入</p>
     */
    @Schema(description = "节点确认金额（含税），单位：万元；仅统计已确认收款单")
    private BigDecimal taxValidNodeAmount;

    /**
     * 累计已收款金额，单位：万元
     * <p>口径：该节点下全部未删除收款单之和（含待确认），与后端收款额度校验口径一致</p>
     */
    @Schema(description = "累计已收款金额（含待确认），单位：万元")
    private BigDecimal receivedAmount;

    /**
     * 其中待确认收款金额，单位：万元
     * <p>待确认单据同样占用节点可收款额度</p>
     */
    @Schema(description = "其中待确认收款金额，单位：万元")
    private BigDecimal pendingReceiptAmount;

    /**
     * 剩余可收款金额，单位：万元
     * <p>= 节点含税金额 - 累计已收款金额（含待确认），最小为 0</p>
     */
    @Schema(description = "剩余可收款金额，单位：万元")
    private BigDecimal remainingReceivableAmount;

    /**
     * 累计已付款金额，单位：万元
     * <p>口径：该节点下全部未删除付款单之和（含待确认），与后端付款额度校验口径一致</p>
     */
    @Schema(description = "累计已付款金额（含待确认），单位：万元")
    private BigDecimal paidAmount;

    /**
     * 其中待确认付款金额，单位：万元
     * <p>待确认单据同样占用节点可付款额度</p>
     */
    @Schema(description = "其中待确认付款金额，单位：万元")
    private BigDecimal pendingPaymentAmount;

    /**
     * 剩余可付款金额，单位：万元
     * <p>= 节点含税金额 - 累计已付款金额（含待确认），最小为 0</p>
     */
    @Schema(description = "剩余可付款金额，单位：万元")
    private BigDecimal remainingPayableAmount;

    /**
     * 实际完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "实际完成时间")
    private LocalDate actualCompletionDate;

    /**
     * 节点状态
     */
    @Schema(description = "节点状态")
    private ContractNodeStatusEnum nodeStatus;

    /**
     * 是否完成节点发票
     */
    @Schema(description = "是否完成节点发票")
    private Boolean completeNodeInvoice;

    /**
     * 发票金额
     */
    @Schema(description = "发票金额")
    private BigDecimal invoiceTotal;

    /**
     * 附件
     */
    @Schema(description = "附件")
    private List<ProofFileDTO> attachments;

    /**
     * 附件JSON（数据库存储值，仅服务层内部解析用，不输出）
     */
    @JsonIgnore
    private String attachmentInfo;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
