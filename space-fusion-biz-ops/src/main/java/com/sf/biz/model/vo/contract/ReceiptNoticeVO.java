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
 * 到款通知单VO（含项目、合同、节点冗余信息）
 */
@Schema(description = "到款通知单VO")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptNoticeVO {

    @Schema(description = "到款通知单ID")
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

    @Schema(description = "项目合同类型（应为 RECEIVABLE 项目收款合同）")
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

    @Schema(description = "节点累计已到款金额（万元）")
    private BigDecimal nodeAccumulatedAmount;

    @Schema(description = "节点剩余可到款金额（万元）")
    private BigDecimal nodeRemainingAmount;

    @Schema(description = "到款金额（万元）")
    private BigDecimal receiptAmount;

    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
    @Schema(description = "到款日期，格式 yyyy-MM-dd")
    private LocalDate receiptDate;

    @Schema(description = "付款单位")
    private String payerUnit;

    @Schema(description = "到款描述")
    private String receiptDescription;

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
