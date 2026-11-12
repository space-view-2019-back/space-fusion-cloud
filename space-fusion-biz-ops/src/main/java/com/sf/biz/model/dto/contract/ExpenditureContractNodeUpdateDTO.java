package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 合同节点更新DTO
 */
@Schema(description = "支出合同节点更新DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenditureContractNodeUpdateDTO {


    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    @Schema(description = "节点ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    /**
     * 节点ID
     */
    @Schema(description = "节点ID")
    private Long nodeId;


    /**
     * 节点名称
     */
    @NotBlank(message = "节点名称不能为空")
    @Size(max = 200, message = "节点名称长度不能超过200字符")
    @Schema(description = "节点名称，必填，最长200字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nodeName;

    /**
     * 计划时间
     */
    @NotNull(message = "计划时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "计划时间，必填，格式 yyyy-MM-dd", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate plannedDate;


    /**
     * 实际完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "实际完成时间，格式 yyyy-MM-dd")
    private LocalDate actualCompletionDate;

    /**
     * 是否完成节点发票
     */
    @Schema(description = "是否完成节点发票")
    private Boolean completeNodeInvoice;

    /**
     * 节点金额（含税）
     */
    @NotNull(message = "节点金额(含税)不能为空")
    @DecimalMin(value = "0.01", message = "节点金额(含税)必须大于0")
    @Schema(description = "节点金额（含税），必填，必须大于0", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal nodeAmountIncludingTax;


    @Schema(description = "付款明细，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty
    private List<RContractsSubjectNodes.PaymentInfo> paymentInfos;


}
