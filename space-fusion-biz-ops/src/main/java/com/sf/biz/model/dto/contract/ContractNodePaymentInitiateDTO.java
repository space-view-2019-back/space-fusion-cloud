package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.util.ServiceUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 发起节点付款DTO
 *
 * @since 2026-12-21
 */
@Schema(description = "发起节点付款DTO")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodePaymentInitiateDTO extends BaseDTO {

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
     * 付款金额（万元）
     */
    @NotNull(message = "付款金额不能为空")
    @DecimalMin(value = ServiceUtil.MIN_AMOUNT, message = "付款金额必须大于0.000001")
    @Schema(description = "付款金额（万元），必填，同一节点累计金额（含待确认）不得超过节点含税金额",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal paymentAmount;

    /**
     * 付款日期
     */
    @NotNull(message = "付款日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "付款日期，必填，格式 yyyy-MM-dd", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate paymentDate;

    /**
     * 收款单位（对方单位）
     */
    @NotBlank(message = "收款单位不能为空")
    @Size(max = 200, message = "收款单位长度不能超过200字符")
    @Schema(description = "收款单位（对方单位），必填，默认带出合同对方单位，可修改",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String payeeUnit;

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
    @DecimalMin(value = "0", message = "税率不能小于0")
    @DecimalMax(value = "100", message = "税率不能大于100")
    @Schema(description = "税率（%），非必填，默认取发票类型对应税率")
    private BigDecimal taxRate;

    /**
     * 付款描述
     */
    @Size(max = 1000, message = "付款描述长度不能超过1000字符")
    @Schema(description = "付款描述，非必填，最长1000字")
    private String paymentDescription;

    /**
     * 发起附件（付款凭证）
     * <p>发起付款必填：至少一份有效文件（fileUrl 非空）</p>
     */
    @Valid
    @NotEmpty(message = "发起付款必须上传付款凭证")
    @Schema(description = "发起附件（付款凭证），必填，至少一份；元素含 fileName/fileUrl/fileSize",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ProofFileDTO> attachments;
}
