package com.sf.biz.model.vo.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 合同节点导入解析行
 * <p>
 * 模板列：序号、项目名称、所属合同、合同标的、节点名称、计划完成时间、合同节点金额（万元）。
 * 节点字段与 {@link com.sf.biz.model.dto.contract.ContractSubjectNodeDTO} 一致（驼峰），
 * 前端可直接取用去调批量保存接口。
 * </p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Schema(description = "合同节点导入解析行，节点字段与合同节点保存DTO一致")
@Data
public class ContractNodeImportRowVO {

    /**
     * Excel 行号（从 1 开始，便于前端定位）
     */
    @Schema(description = "Excel 行号")
    private Integer rowNum;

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
     * 计划完成时间（模板列名：计划完成时间）
     */
    @Schema(description = "计划完成时间，格式 yyyy-MM-dd，模板列名：计划完成时间")
    private LocalDate plannedDate;

    /**
     * 合同节点金额（含税），单位：万元（模板列名：合同节点金额（万元））
     */
    @Schema(description = "合同节点金额（含税），单位：万元，模板列名：合同节点金额（万元）")
    private BigDecimal taxNodeAmount;

    /**
     * 匹配到的合同标的ID（匹配失败为 null）
     */
    @Schema(description = "匹配到的合同标的ID；匹配失败为 null")
    private Long contractSubjectId;

    /**
     * 行校验 / 匹配错误信息（正常为 null）
     */
    @Schema(description = "行错误信息；解析正常为 null")
    private String errorMsg;

}
