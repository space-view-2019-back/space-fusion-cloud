package com.sf.biz.model.dto.contract;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BReceiptNotice;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 到款通知单分页查询DTO
 */
@Schema(description = "到款通知单分页查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ReceiptNoticePageQueryDTO extends Page<BReceiptNotice> {

    /**
     * 主键ID
     */
    @Schema(description = "到款通知单ID")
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
     * 付款单位（模糊查询）
     */
    @Schema(description = "付款单位，模糊查询")
    private String payerUnit;

    /**
     * 到款日期起
     */
    @Schema(description = "到款日期起，格式 yyyy-MM-dd")
    private LocalDate receiptDateStart;

    /**
     * 到款日期止
     */
    @Schema(description = "到款日期止，格式 yyyy-MM-dd")
    private LocalDate receiptDateEnd;

}
