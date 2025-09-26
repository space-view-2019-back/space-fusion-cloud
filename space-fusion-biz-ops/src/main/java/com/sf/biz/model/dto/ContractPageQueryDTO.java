package com.sf.biz.model.dto;

import com.sf.biz.model.enums.ContractNatureEnum;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 合同分页查询DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractPageQueryDTO {

    /**
     * 页码
     */
    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码必须大于0")
    private Long page;

    /**
     * 页大小
     */
    @NotNull(message = "页大小不能为空")
    @Min(value = 1, message = "页大小必须大于0")
    private Long size;

    /**
     * 合同名称（模糊查询）
     */
    private String contractName;

    /**
     * 合同编号（模糊查询）
     */
    private String contractNumber;

    /**
     * 对方单位（模糊查询）
     */
    private String counterpartyUnit;

    /**
     * 合同性质
     */
    private ContractNatureEnum contractNature;

    /**
     * 所属项目（模糊查询）
     */
    private String projectName;

    /**
     * 合同经办人ID
     */
    private Long contractHandlerId;
}
