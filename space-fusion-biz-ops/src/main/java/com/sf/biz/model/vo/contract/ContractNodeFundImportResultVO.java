package com.sf.biz.model.vo.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 合同节点收付款实绩导入落库结果
 *
 * @author Wh
 * @since 2026-12-21
 */
@Schema(description = "合同节点收付款实绩导入落库结果")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeFundImportResultVO {

    /**
     * 提交行数
     */
    @Schema(description = "提交行数")
    private Integer totalCount;

    /**
     * 成功导入行数
     */
    @Schema(description = "成功导入行数")
    private Integer successCount;

    /**
     * 失败行数（校验不通过被跳过的行）
     */
    @Schema(description = "失败行数，校验不通过被跳过的行")
    private Integer failCount;

    /**
     * 失败明细
     */
    @Schema(description = "失败明细")
    private List<FailedRow> failedRows;

    /**
     * 导入失败行
     */
    @Schema(description = "导入失败行")
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FailedRow {

        /**
         * Excel 行号
         */
        @Schema(description = "Excel 行号")
        private Integer rowNum;

        /**
         * 失败原因
         */
        @Schema(description = "失败原因")
        private String errorMsg;
    }

}
