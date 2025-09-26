package com.sf.biz.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 型号节点分页查询VO
 *
 * @author Wh
 * @since 2025-09-18
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelNodePageVO {

    /**
     * 关联表ID
     */
    private Long id;

    /**
     * 型号ID
     */
    private Long modelId;

    /**
     * 型号名称
     */
    private String modelName;

    /**
     * 型号代号
     */
    private String modelCode;

    /**
     * 型号类型
     */
    private String modelType;

    /**
     * 节点ID
     */
    private Long nodeId;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 节点性质
     */
    private String nodeType;

    /**
     * 节点金额
     */
    private BigDecimal nodeAmount;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 创建人姓名
     */
    private String createdByName;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;

    /**
     * 更新人姓名
     */
    private String updatedByName;
}
