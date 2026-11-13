package com.sf.biz.model.dto.contract;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.enums.ContractNatureEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 合同分页查询DTO
 */
@Schema(description = "合同分页查询DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractPageQueryDTO extends Page<BContracts> {

    /**
     * 合同名称（模糊查询）
     */
    @Schema(description = "合同名称，模糊查询")
    private String contractName;

    /**
     * 合同编号（模糊查询）
     */
    @Schema(description = "合同编号，模糊查询")
    private String contractNumber;

    /**
     * 对方单位（模糊查询）
     */
    @Schema(description = "对方单位，模糊查询")
    private String counterpartyUnit;

    /**
     * 项目合同类型：项目收款合同（RECEIVABLE）、项目付款合同（EXPENDITURE）
     */
    @Schema(description = "项目合同类型：项目收款合同、项目付款合同")
    private ContractNatureEnum contractNature;

    /**
     * 所属项目（模糊查询）
     */
    @Schema(description = "所属项目名称，模糊查询")
    private String projectName;

    /**
     * 合同经办人ID
     */
    @Schema(description = "合同经办人ID")
    private Long contractHandlerId;

    /**
     * 数据ID
     */
    @Schema(description = "数据ID")
    private Long id;

    public ContractPageQueryDTO(Long id) {
        this.id = id;
        this.size = 1;
        this.current = 1;
    }
}
