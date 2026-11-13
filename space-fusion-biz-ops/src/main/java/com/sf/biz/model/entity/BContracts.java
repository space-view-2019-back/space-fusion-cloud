package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.biz.model.enums.ContractNatureEnum;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sf.core.model.enums.DeleteFlagEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 合同信息主表
 * </p>
 *
 * @author Wh
 * @since 2025-09-17
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_contracts")
public class BContracts extends  BaseEntity  implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 合同名称
     */
    private String contractName;

    /**
     * 合同编号
     */
    private String contractNumber;

    /**
     * 对方单位
     */
    private String counterpartyUnit;

    /**
     * 项目合同类型：项目收款合同（RECEIVABLE）、项目付款合同（EXPENDITURE）
     * 决定合同创建时维护收款节点还是付款节点
     */
    private ContractNatureEnum contractNature;

    /**
     * 签署时间
     */
    private LocalDate signingDate;

    /**
     * 采购方式
     */
    private String procurementMethod;

    /**
     * 合同经办人
     */
    private Long contractHandlerId;

    /**
     *   是否为系统节点
     */
    private boolean systemNode;

}
