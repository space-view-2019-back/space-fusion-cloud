package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.dto.BaseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 到款通知单保存DTO（需求 V0.41 §4.5.1.4.2）
 */
@Schema(description = "到款通知单保存DTO")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ReceiptNoticeSaveDTO extends BaseDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同不能为空")
    @Schema(description = "合同ID，必填，且必须为项目收款合同", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractId;

    /**
     * 合同节点ID
     */
    @NotNull(message = "合同节点不能为空")
    @Schema(description = "合同节点ID，必填，须属于所选合同", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractNodeId;

    /**
     * 到款金额（万元）
     */
    @NotNull(message = "到款金额不能为空")
    @DecimalMin(value = "0", message = "到款金额不能小于0")
    @Schema(description = "到款金额（万元），必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal receiptAmount;

    /**
     * 到款日期
     */
    @NotNull(message = "到款日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "到款日期，必填，格式 yyyy-MM-dd", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate receiptDate;

    /**
     * 付款单位
     */
    @NotBlank(message = "付款单位不能为空")
    @Size(max = 200, message = "付款单位长度不能超过200字符")
    @Schema(description = "付款单位，必填，默认带出合同对方单位，可修改", requiredMode = Schema.RequiredMode.REQUIRED)
    private String payerUnit;

    /**
     * 到款描述
     */
    @Size(max = 1000, message = "到款描述长度不能超过1000字符")
    @Schema(description = "到款描述，非必填，最长1000字")
    private String receiptDescription;

}
