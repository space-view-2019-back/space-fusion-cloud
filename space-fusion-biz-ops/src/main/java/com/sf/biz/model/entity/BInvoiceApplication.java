package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.biz.model.enums.InvoiceTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 发票开具申请单（收款节点开票申请登记）
 * </p>
 *
 * @since 2026-11-16
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_invoice_application")
public class BInvoiceApplication extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 所属项目ID（由合同标的带出，冗余存储便于统计）
     */
    private Long projectId;

    /**
     * 合同ID（必须为项目收款合同）
     */
    private Long contractId;

    /**
     * 合同标的ID
     */
    private Long contractSubjectId;

    /**
     * 收款节点ID（r_contracts_subject_nodes.id）
     */
    private Long contractNodeId;

    /**
     * 本次开具金额（元）
     */
    private BigDecimal invoiceAmount;

    /**
     * 发票种类
     */
    private InvoiceTypeEnum invoiceType;

    /**
     * 发票税率（%）
     */
    private BigDecimal taxRate;

}
