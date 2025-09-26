package com.sf.biz.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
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
 * 合同节点更新DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeUpdateDTO {

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    private Long id;

    /**
     * 关联的合同ID
     */
    @NotNull(message = "合同ID不能为空")
    private Long contractId;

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
     * 实际完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate actualCompletionDate;

    /**
     * 是否完成节点发票
     */
    private Boolean completeNodeInvoice;

    /**
     * 节点金额（含税）
     */
    @NotNull(message = "节点金额(含税)不能为空")
    @DecimalMin(value = "0.01", message = "节点金额(含税)必须大于0")
    private BigDecimal nodeAmountIncludingTax;

    /**
     * 确认节点金额（含税）
     */
    private BigDecimal validNodeAmountIncludingTax;

    /**
     * 节点收/支时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate paymentDate;

    /**
     * 节点状态
     */
    private ContractNodeStatusEnum nodeStatus;
}
