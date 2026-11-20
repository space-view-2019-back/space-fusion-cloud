package com.sf.biz.model.vo.contract;

import com.sf.biz.model.enums.ContractNatureEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 合同导入解析行
 * <p>字段名与 {@link com.sf.biz.model.dto.contract.ContractCreateDTO} 保持一致（驼峰），
 * 前端可直接取用填充合同草稿，不落库。
 * 合同标的、合同标的节点、是否为系统节点不参与导入。</p>
 *
 * @author Wh
 * @since 2026-11-20
 */
@Schema(description = "合同导入解析行，字段与合同创建DTO一致")
@Data
public class ContractImportRowVO {

    /**
     * Excel 行号（从 1 开始，便于前端定位）
     */
    @Schema(description = "Excel 行号")
    private Integer rowNum;

    /**
     * 合同名称（模板列名：合同名称）
     */
    @Schema(description = "合同名称")
    private String contractName;

    /**
     * 合同编号（模板列名：合同编号）
     */
    @Schema(description = "合同编号")
    private String contractNumber;

    /**
     * 对方单位（模板列名：对方单位）
     */
    @Schema(description = "对方单位")
    private String counterpartyUnit;

    /**
     * 项目合同类型（模板列名：项目合同类型）
     */
    @Schema(description = "项目合同类型：RECEIVABLE-项目收款合同，EXPENDITURE-项目付款合同")
    private ContractNatureEnum contractNature;

    /**
     * 采购方式（模板列名：采购方式）
     */
    @Schema(description = "采购方式，中文原文")
    private String procurementMethod;

    /**
     * 签署时间（模板列名：签署时间）
     */
    @Schema(description = "签署时间，格式 yyyy-MM-dd")
    private LocalDate signingDate;

    /**
     * 合同经办人姓名（模板列名：合同经办人，填写的为系统内用户姓名）
     * <p>对应创建 DTO 的 contractHandlerId，导入只返回人名原文，由前端选择/匹配用户。</p>
     */
    @Schema(description = "合同经办人姓名，模板填写的姓名原文")
    private String contractHandlerName;

}
