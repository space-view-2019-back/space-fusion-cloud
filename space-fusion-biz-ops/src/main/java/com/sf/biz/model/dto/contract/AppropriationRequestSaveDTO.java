package com.sf.biz.model.dto.contract;

import com.sf.biz.model.dto.BaseDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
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
 * 合同经费拨款请示保存DTO（需求 V0.41 §4.5.1.4.3）
 */
@Schema(description = "合同经费拨款请示保存DTO")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class AppropriationRequestSaveDTO extends BaseDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同不能为空")
    @Schema(description = "合同ID，必填，且必须为项目付款合同", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractId;

    /**
     * 合同节点ID
     */
    @NotNull(message = "合同节点不能为空")
    @Schema(description = "合同节点ID，必填，须属于所选合同", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractNodeId;

    /**
     * 本次拨款金额（万元）
     */
    @NotNull(message = "本次拨款金额不能为空")
    @DecimalMin(value = "0", message = "本次拨款金额不能小于0")
    @Schema(description = "本次拨款金额（万元），必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal appropriationAmount;

    /**
     * 发票类型
     */
    @NotBlank(message = "发票类型不能为空")
    @Size(max = 100, message = "发票类型长度不能超过100字符")
    @Schema(description = "发票类型，必填，由字典维护", requiredMode = Schema.RequiredMode.REQUIRED)
    private String invoiceType;

    /**
     * 税率（%）
     */
    @NotNull(message = "税率不能为空")
    @DecimalMin(value = "0", message = "税率不能小于0")
    @DecimalMax(value = "100", message = "税率不能大于100")
    @Schema(description = "税率（%），必填，默认取发票类型对应税率", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal taxRate;

    /**
     * 拨款描述
     */
    @Size(max = 1000, message = "拨款描述长度不能超过1000字符")
    @Schema(description = "拨款描述，非必填，最长1000字")
    private String appropriationDescription;

    /**
     * 付款日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "付款日期，非必填，格式 yyyy-MM-dd；为空时默认取当天，计入「今年已付款金额」口径")
    private LocalDate paymentDate;

    /**
     * 收款单位（对方单位）
     */
    @Size(max = 200, message = "收款单位长度不能超过200字符")
    @Schema(description = "收款单位（对方单位），非必填，默认带出合同对方单位")
    private String payeeUnit;

}
