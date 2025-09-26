package com.sf.biz.model.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

/**
 * 型号节点编辑DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModelNodeEditDTO {

    /**
     * 关联表ID（编辑时必传）
     */
    @NotNull(message = "关联表ID不能为空")
    private Long id;

    /**
     * 型号ID
     */
    @NotNull(message = "型号ID不能为空")
    private Long modelId;

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    private Long nodeId;

    /**
     * 节点性质
     */
    private String nodeType;

    /**
     * 节点金额
     */
    @NotNull(message = "节点金额不能为空")
    @DecimalMin(value = "0.01", message = "节点金额必须大于0")
    private BigDecimal nodeAmount;
}
