package com.sf.biz.model.dto.contract;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BAppropriationRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 合同经费拨款请示分页查询DTO
 */
@Schema(description = "合同经费拨款请示分页查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class AppropriationRequestPageQueryDTO extends Page<BAppropriationRequest> {

    /**
     * 主键ID
     */
    @Schema(description = "拨款请示ID")
    private Long id;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID")
    private Long projectId;

    /**
     * 合同ID
     */
    @Schema(description = "合同ID")
    private Long contractId;

    /**
     * 合同节点ID
     */
    @Schema(description = "合同节点ID")
    private Long contractNodeId;

    /**
     * 项目名称（模糊查询）
     */
    @Schema(description = "项目名称，模糊查询")
    private String projectName;

    /**
     * 合同名称（模糊查询）
     */
    @Schema(description = "合同名称，模糊查询")
    private String contractName;

    /**
     * 发票类型（模糊查询）
     */
    @Schema(description = "发票类型，模糊查询")
    private String invoiceType;

}
