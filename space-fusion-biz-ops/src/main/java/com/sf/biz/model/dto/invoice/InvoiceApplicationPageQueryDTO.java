package com.sf.biz.model.dto.invoice;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BInvoiceApplication;
import com.sf.biz.model.enums.InvoiceTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 发票开具申请单分页查询DTO
 */
@Schema(description = "发票开具申请单分页查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class InvoiceApplicationPageQueryDTO extends Page<BInvoiceApplication> {

    /**
     * 主键ID
     */
    @Schema(description = "发票开具申请单ID")
    private Long id;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long projectId;

    /**
     * 合同ID
     */
    @Schema(description = "合同ID")
    private Long contractId;

    /**
     * 收款节点ID
     */
    @Schema(description = "收款节点ID")
    private Long contractNodeId;

    /**
     * 项目名称（模糊查询）
     */
    @Schema(description = "项目名称，模糊查询")
    private String projectName;

    /**
     * 合同名称（模糊查询）
     */
    @Schema(description = "合同名称，模糊查询")
    private String contractName;

    /**
     * 发票种类
     */
    @Schema(description = "发票种类")
    private InvoiceTypeEnum invoiceType;

}
