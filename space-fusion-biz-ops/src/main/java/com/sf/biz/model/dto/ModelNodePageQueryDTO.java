package com.sf.biz.model.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

/**
 * 型号节点金额分页查询DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModelNodePageQueryDTO {

    /**
     * 页码
     */
    @Min(value = 1, message = "页码必须大于0")
    private Integer pageNum = 1;

    /**
     * 每页大小
     */
    @Min(value = 1, message = "每页大小必须大于0")
    private Integer pageSize = 10;

    /**
     * 型号ID（精确查询）
     */
    private Long modelId;

    /**
     * 型号名称（模糊查询）
     */
    private String modelName;

    /**
     * 型号代号（模糊查询）
     */
    private String modelCode;

    /**
     * 节点ID（精确查询）
     */
    private Long nodeId;

    /**
     * 节点名称（模糊查询）
     */
    private String nodeName;

    /**
     * 节点性质（精确查询）
     */
    private String nodeType;

    /**
     * 节点金额最小值（范围查询）
     */
    private BigDecimal minNodeAmount;

    /**
     * 节点金额最大值（范围查询）
     */
    private BigDecimal maxNodeAmount;

    /**
     * 创建人ID（精确查询）
     */
    private Long createdBy;

    /**
     * 排序字段（createdAt, updatedAt, nodeAmount）
     */
    private String orderBy = "updatedAt";

    /**
     * 排序方向（asc, desc）
     */
    private String orderDirection = "desc";
}
