package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ContractNatureEnum;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 合同更新DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractUpdateDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同ID不能为空")
    private Long id;

    /**
     * 合同名称
     */
    @NotBlank(message = "合同名称不能为空")
    @Size(max = 200, message = "合同名称长度不能超过200字符")
    private String contractName;

    /**
     * 合同编号
     */
    @NotBlank(message = "合同编号不能为空")
    @Size(max = 100, message = "合同编号长度不能超过100字符")
    private String contractNumber;

    /**
     * 对方单位
     */
    @NotBlank(message = "对方单位不能为空")
    @Size(max = 200, message = "对方单位长度不能超过200字符")
    private String counterpartyUnit;

    /**
     * 合同税率
     */
    @NotNull(message = "合同税率不能为空")
    @DecimalMin(value = "0", message = "合同税率不能小于0")
    private BigDecimal taxRate;

    /**
     * 合同标的
     */
    @Size(max = 500, message = "合同标的长度不能超过500字符")
    private String contractSubject;

    /**
     * 合同性质
     */
    @NotNull(message = "合同性质不能为空")
    private ContractNatureEnum contractNature;

    /**
     * 签署时间
     */
    @NotNull(message = "签署时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate signingDate;

    /**
     * 采购方式
     */
    @Size(max = 100, message = "采购方式长度不能超过100字符")
    private String procurementMethod;

    @NotNull(message = "所属项目"+"不能为空")
    private Long projectId;

    /**
     * 合同经办人ID
     */
    @NotNull(message = "合同经办人不能为空")
    private Long contractHandlerId;


}
