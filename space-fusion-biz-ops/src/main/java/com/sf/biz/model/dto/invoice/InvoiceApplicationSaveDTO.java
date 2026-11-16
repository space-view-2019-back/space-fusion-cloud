package com.sf.biz.model.dto.invoice;

import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.model.enums.InvoiceTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 发票开具申请单保存DTO
 */
@Schema(description = "发票开具申请单保存DTO")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class InvoiceApplicationSaveDTO extends BaseDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同不能为空")
    @Schema(description = "合同ID，必填，且必须为项目收款合同", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractId;

    /**
     * 收款节点ID
     */
    @NotNull(message = "收款节点不能为空")
    @Schema(description = "收款节点ID，必填，须属于所选合同", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractNodeId;

    /**
     * 本次开具金额（元）
     */
    @NotNull(message = "本次开具金额不能为空")
    @DecimalMin(value = "0.01", message = "本次开具金额必须大于0")
    @Schema(description = "本次开具金额（元），必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal invoiceAmount;

    /**
     * 发票种类
     */
    @NotNull(message = "发票种类不能为空")
    @Schema(description = "发票种类，必填，取值范围：SERVICE-服务业、CONSTRUCTION-建筑业、VAT_SPECIAL-增值税专用发票、VAT_ORDINARY-增值税普通发票",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private InvoiceTypeEnum invoiceType;

    /**
     * 发票税率（%）
     */
    @NotNull(message = "发票税率不能为空")
    @DecimalMin(value = "0", message = "发票税率不能小于0")
    @DecimalMax(value = "100", message = "发票税率不能大于100")
    @Schema(description = "发票税率（%），必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal taxRate;

}
