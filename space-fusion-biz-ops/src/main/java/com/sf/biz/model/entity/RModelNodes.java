package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 型号节点关联表，用于记录各型号下节点的金额
 * </p>
 *
 * @author Wh
 * @since 2025-09-18
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_model_nodes")
public class RModelNodes implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 型号ID
     */
    private Long modelId;

    /**
     * 节点ID
     */
    private Long nodeId;

    /**
     * 节点金额
     */
    private BigDecimal nodeAmount;


    /**
     * 节点性质
     */
    private  String nodeType;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;
}
