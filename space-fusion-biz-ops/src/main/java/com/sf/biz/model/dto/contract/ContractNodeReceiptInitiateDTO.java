package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.util.ServiceUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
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
 * 发起节点收款DTO
 */
@Schema(description = "发起节点收款DTO")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodeReceiptInitiateDTO extends BaseDTO {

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
     * 收款金额（万元）
     */
    @NotNull(message = "收款金额不能为空")
    @DecimalMin(value = ServiceUtil.MIN_AMOUNT, message = "收款金额必须大于0.000001")
    @Schema(description = "收款金额（万元），必填，同一节点累计金额不得超过节点含税金额",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal receiptAmount;

    /**
     * 收款日期
     */
    @NotNull(message = "收款日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "收款日期，必填，格式 yyyy-MM-dd", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate receiptDate;

    /**
     * 付款单位
     */
    @NotBlank(message = "付款单位不能为空")
    @Size(max = 200, message = "付款单位长度不能超过200字符")
    @Schema(description = "付款单位，必填，默认带出合同对方单位，可修改", requiredMode = Schema.RequiredMode.REQUIRED)
    private String payerUnit;

    /**
     * 收款描述
     */
    @Size(max = 1000, message = "收款描述长度不能超过1000字符")
    @Schema(description = "收款描述，非必填，最长1000字")
    private String receiptDescription;

    /**
     * 发起附件（请款凭证）
     * <p>负责人发起请款必填：至少一份有效文件（fileUrl 非空）</p>
     */
    @Valid
    @NotEmpty(message = "发起收款必须上传请款凭证")
    @Schema(description = "发起附件（请款凭证），必填，至少一份；元素含 fileName/fileUrl/fileSize",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ProofFileDTO> attachments;
}
