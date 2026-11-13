package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 合同经费拨款请示（付款节点付款实绩登记）
 * </p>
 *
 * @since 2026-11-13
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_appropriation_request")
public class BAppropriationRequest extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 所属项目ID（由合同标的带出，冗余存储便于统计）
     */
    private Long projectId;

    /**
     * 合同ID（必须为项目付款合同）
     */
    private Long contractId;

    /**
     * 合同标的ID
     */
    private Long contractSubjectId;

    /**
     * 合同节点ID（r_contracts_subject_nodes.id）
     */
    private Long contractNodeId;

    /**
     * 本次拨款金额（万元）
     */
    private BigDecimal appropriationAmount;

    /**
     * 发票类型（字典维护）
     */
    private String invoiceType;

    /**
     * 税率（%）
     */
    private BigDecimal taxRate;

    /**
     * 拨款描述
     */
    private String appropriationDescription;

}
