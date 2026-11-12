package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 合同节点创建DTO
 */
@Schema(description = "合同节点创建DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeCreateDTO {

    /**
     * 关联的合同ID
     */
    @NotNull
    @Schema(description = "关联的合同ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractId;

    /**
     * 合同节点ID
     */
    @Schema(description = "合同节点ID")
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
     * 节点金额（含税）
     */
    @NotNull(message = "节点金额(含税)不能为空")
    @DecimalMin(value = "0.01", message = "节点金额(含税)必须大于0")
    @Schema(description = "节点金额（含税），必填，必须大于0", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal nodeAmountIncludingTax;

    /**
     * 实际完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "实际完成时间，格式 yyyy-MM-dd")
    private LocalDate actualCompletionDate;

}
