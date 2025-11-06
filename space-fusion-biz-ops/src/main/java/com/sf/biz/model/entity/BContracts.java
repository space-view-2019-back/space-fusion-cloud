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
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_contracts")
public class BContracts implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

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
     * 总金额(含税)
     */
    private BigDecimal totalAmountIncludingTax;

    /**
     * 合同税率
     */
    private BigDecimal taxRate;

    /**
     * 总金额(未税)
     */
    private BigDecimal totalAmountExcludingTax;

    /**
     * 合同标的
     */
    private String contractSubject;

    /**
     * 合同性质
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
     * 所属项目
     */
    private Long projectId;

    /**
     * 合同经办人
     */
    private Long contractHandlerId;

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

    /**
     *   是否为系统节点
     */
    private boolean systemNode;


    /**
     * 删除标识
     */
    private DeleteFlagEnum delFlag = DeleteFlagEnum.NORMAL;


}
