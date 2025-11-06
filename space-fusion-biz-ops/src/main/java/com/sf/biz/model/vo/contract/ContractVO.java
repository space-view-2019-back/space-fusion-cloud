package com.sf.biz.model.vo.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ContractNatureEnum;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 合同信息VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractVO {

    /**
     * 主键ID
     */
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
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate signingDate;

    /**
     * 采购方式
     */
    private String procurementMethod;

    /**
     * 所属项目
     */
    private String projectName;

    /**
     * 合同经办人ID
     */
    private Long contractHandlerId;

    /**
     * 所属项目ID
     */
    private Long projectId;

    /**
     * 合同经办人姓名
     */
    private String contractHandlerName;

    /**
     * 合同累计金额
     */
    private BigDecimal accumulatedAmount;

    /**
     * 合同累计比例
     */
    private BigDecimal accumulatedRatio;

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

    /**
     *   是否为系统节点
     */
    private boolean systemNode;

    /**
     * 合同节点列表
     */
    private List<ContractNodeVO> contractNodes;

}
