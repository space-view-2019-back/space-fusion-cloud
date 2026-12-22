package com.sf.biz.model.vo.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 合同节点收付款实绩导入解析行
 * <p>
 * 模板列：序号、类型、项目名称、所属合同、合同标的、节点名称、金额（万元）、收/付款日期、
 * 付款单位、收/付款描述、发票类型、税率（%）、实际完成时间、是否已收到发票。
 * 前端可直接取用去调批量保存接口。
 * </p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Schema(description = "合同节点收付款实绩导入解析行")
@Data
public class ContractNodeFundImportRowVO {

    /**
     * Excel 行号（从 1 开始，便于前端定位）
     */
    @Schema(description = "Excel 行号")
    private Integer rowNum;

    /**
     * 类型（模板列名：类型）
     * <p>取值：收款 / 付款；其余值一律报错。</p>
     */
    @Schema(description = "类型，收款 / 付款，模板列名：类型")
    private String fundType;

    /**
     * 项目名称（模板列名：项目名称）
     * <p>按「项目名称」或「项目代号」在库中匹配项目。</p>
     */
    @Schema(description = "项目名称，模板列名：项目名称")
    private String projectName;

    /**
     * 所属合同（模板列名：所属合同）
     * <p>按「合同名称」或「合同编号」在库中匹配合同。</p>
     */
    @Schema(description = "所属合同，模板列名：所属合同")
    private String contractName;

    /**
     * 合同标的（模板列名：合同标的）
     */
    @Schema(description = "合同标的，模板列名：合同标的")
    private String subjectContent;

    /**
     * 节点名称（模板列名：节点名称）
     */
    @Schema(description = "节点名称，模板列名：节点名称")
    private String nodeName;

    /**
     * 收 / 付款金额，单位：万元（模板列名：金额（万元））
     */
    @Schema(description = "收/付款金额，单位：万元，模板列名：金额（万元）")
    private BigDecimal amount;

    /**
     * 收 / 付款日期（模板列名：收/付款日期）
     */
    @Schema(description = "收/付款日期，格式 yyyy-MM-dd，模板列名：收/付款日期")
    private LocalDate fundDate;

    /**
     * 付款单位（模板列名：付款单位）
     */
    @Schema(description = "付款单位，模板列名：付款单位")
    private String payerUnit;

    /**
     * 收 / 付款描述（模板列名：收/付款描述）
     */
    @Schema(description = "收/付款描述，模板列名：收/付款描述")
    private String fundDescription;

    /**
     * 发票类型（模板列名：发票类型）
     */
    @Schema(description = "发票类型，模板列名：发票类型")
    private String invoiceType;

    /**
     * 税率（%）（模板列名：税率（%））
     */
    @Schema(description = "税率（%），模板列名：税率（%）")
    private BigDecimal taxRate;

    /**
     * 实际完成时间（模板列名：实际完成时间）
     */
    @Schema(description = "实际完成时间，格式 yyyy-MM-dd，模板列名：实际完成时间")
    private LocalDate actualCompletionDate;

    /**
     * 是否已收到发票（模板列名：是否已收到发票）
     */
    @Schema(description = "是否已收到发票，模板列名：是否已收到发票")
    private Boolean receivedInvoice;

    /**
     * 匹配到的合同标的ID（匹配失败为 null）
     */
    @Schema(description = "匹配到的合同标的ID；匹配失败为 null")
    private Long contractSubjectId;

    /**
     * 匹配到的合同节点ID（匹配失败为 null）
     */
    @Schema(description = "匹配到的合同节点ID；匹配失败为 null")
    private Long contractNodeId;

    /**
     * 行校验 / 匹配错误信息（正常为 null）
     */
    @Schema(description = "行错误信息；解析正常为 null")
    private String errorMsg;

}
