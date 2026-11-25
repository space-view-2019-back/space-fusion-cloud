package com.sf.biz.model.dto.contract;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.RContractFavorite;
import com.sf.biz.model.enums.ContractNatureEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 合同收藏分页查询DTO
 */
@Schema(description = "合同收藏分页查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractFavoritePageQueryDTO extends Page<RContractFavorite> {

    /**
     * 收藏人ID
     * <p>由服务端按当前登录用户填充，前端无需传值</p>
     */
    @Schema(description = "收藏人ID，服务端填充，前端无需传值", hidden = true)
    private Long userId;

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
}
