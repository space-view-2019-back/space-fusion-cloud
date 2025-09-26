package com.sf.biz.model.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 型号节点金额汇总DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModelNodeAmountSummaryDTO {

    /**
     * 型号ID
     */
    @NotNull(message = "型号ID不能为空")
    private Long modelId;

    /**
     * 型号节点信息集合
     */
    @NotNull(message = "型号节点信息不能为空")
    @Valid
    private List<ModelNodeInfo> modelNodes;

    /**
     * 型号节点信息
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModelNodeInfo {
        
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
        private BigDecimal nodeAmount;
    }
}
