package com.sf.biz.model.vo.contract;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ContractNatureEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 合同经费拨款请示VO（含项目、合同、节点冗余信息）
 */
@Schema(description = "合同经费拨款请示VO")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppropriationRequestVO {

    @Schema(description = "拨款请示ID")
    private Long id;

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "项目编号")
    private String projectNumber;

    @Schema(description = "合同ID")
    private Long contractId;

    @Schema(description = "合同名称")
    private String contractName;

    @Schema(description = "合同编号")
    private String contractNumber;

    @Schema(description = "项目合同类型（应为 EXPENDITURE 项目付款合同）")
    private ContractNatureEnum contractNature;

    @Schema(description = "合同标的ID")
    private Long contractSubjectId;

    @Schema(description = "合同标的描述")
    private String subjectContent;

    @Schema(description = "合同节点ID")
    private Long contractNodeId;

    @Schema(description = "合同节点名称")
    private String nodeName;

    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
    @Schema(description = "节点计划时间，格式 yyyy-MM-dd")
    private LocalDate plannedDate;

    @Schema(description = "节点金额（含税，万元）")
    private BigDecimal taxNodeAmount;

    @Schema(description = "节点累计已拨款金额（万元）")
    private BigDecimal nodeAccumulatedAmount;

    @Schema(description = "节点剩余可拨款金额（万元）")
    private BigDecimal nodeRemainingAmount;

    @Schema(description = "本次拨款金额（万元）")
    private BigDecimal appropriationAmount;

    @Schema(description = "发票类型")
    private String invoiceType;

    @Schema(description = "税率（%）")
    private BigDecimal taxRate;

    @Schema(description = "拨款描述")
    private String appropriationDescription;

    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
    @Schema(description = "付款日期，格式 yyyy-MM-dd")
    private LocalDate paymentDate;

    @Schema(description = "收款单位（对方单位）")
    private String payeeUnit;

    @Schema(description = "来源：MARKET-登记即已确认，LEADER_REQUEST-负责人发起付款")
    private String sourceType;

    @Schema(description = "来源中文描述")
    private String sourceTypeDesc;

    @Schema(description = "确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认")
    private String confirmStatus;

    @Schema(description = "确认状态中文描述")
    private String confirmStatusDesc;

    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @Schema(description = "确认时间")
    private LocalDateTime confirmTime;

    @Schema(description = "确认人ID")
    private Long confirmUserId;

    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "创建人ID")
    private Long createdBy;

    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    @Schema(description = "更新人ID")
    private Long updatedBy;

}
