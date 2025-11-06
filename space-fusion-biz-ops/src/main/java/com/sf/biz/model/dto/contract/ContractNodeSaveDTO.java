package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 合同节点创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeSaveDTO {

    /**
     * 合同节点ID
     */
    private Long id;

    /**
     * 关联的合同ID
     */
    private Long contractId;

    /**
     * 合同节点ID
     */
    private Long nodeId;

    /**
     * 节点名称
     */
    @NotBlank(message = "节点名称不能为空")
    @Size(max = 200, message = "节点名称长度不能超过200字符")
    private String nodeName;

    /**
     * 计划时间
     */
    @NotNull(message = "计划时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate plannedDate;

    /**
     * 节点金额（含税）
     */
    @NotNull(message = "节点金额(含税)不能为空")
    @DecimalMin(value = "0.000001", message = "节点金额(含税)必须大于0.000001")
    private BigDecimal nodeAmountIncludingTax;

    /**
     * 实际完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate actualCompletionDate;

}
