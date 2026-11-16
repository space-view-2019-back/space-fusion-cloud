package com.sf.biz.model.vo.invoice;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.InvoiceTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 发票开具申请单VO（含项目、合同、收款节点冗余信息）
 */
@Schema(description = "发票开具申请单VO")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceApplicationVO {

    @Schema(description = "发票开具申请单ID")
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

    @Schema(description = "合同标的ID")
    private Long contractSubjectId;

    @Schema(description = "合同标的描述")
    private String subjectContent;

    @Schema(description = "收款节点ID")
    private Long contractNodeId;

    @Schema(description = "收款节点名称")
    private String nodeName;

    @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
    @Schema(description = "节点计划时间，格式 yyyy-MM-dd")
    private LocalDate plannedDate;

    @Schema(description = "节点金额（含税，万元）")
    private BigDecimal taxNodeAmount;

    @Schema(description = "收款节点累计已开具金额（元）")
    private BigDecimal nodeInvoiceAmount;

    @Schema(description = "本次开具金额（元）")
    private BigDecimal invoiceAmount;

    @Schema(description = "发票种类")
    private InvoiceTypeEnum invoiceType;

    @Schema(description = "发票税率（%）")
    private BigDecimal taxRate;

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

    /**
     * 发票种类描述（便于前端直接展示）
     *
     * @return 发票种类中文描述
     */
    @Schema(description = "发票种类描述")
    public String getInvoiceTypeDesc() {
        return invoiceType == null ? null : invoiceType.getDesc();
    }

}
