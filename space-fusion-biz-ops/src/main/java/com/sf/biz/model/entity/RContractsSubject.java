package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 合同信息主表
 * </p>
 *
 * @author Wh
 * @since 2025-11-12
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_contracts_subject")
public class RContractsSubject extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;


    /**
     * 合同ID
     */
    private Long contractId;


    /**
     * 总金额(含税)
     */
    private BigDecimal taxAmount;

    /**
     * 合同税率
     */
    private BigDecimal taxRate;

    /**
     * 标的内容
     */
    private String subjectContent;

    /**
     * 所属项目ID
     */
    private Long projectId;

    /**
     * 数量
     */
    private Integer quantity;

}
