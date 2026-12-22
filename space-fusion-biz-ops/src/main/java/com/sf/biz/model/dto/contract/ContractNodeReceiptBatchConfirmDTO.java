package com.sf.biz.model.dto.contract;

import com.sf.biz.model.dto.BaseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 批量确认节点收款DTO
 * <p>用于「确认收款」弹窗中一次确认多条已发起的节点收款单，多条单据共用同一份确认凭证。</p>
 */
@Schema(description = "批量确认节点收款DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodeReceiptBatchConfirmDTO extends BaseDTO {

    /**
     * 节点收款单ID列表
     * <p>必填：至少一条；同一条收款单不可重复确认。</p>
     */
    @NotEmpty(message = "收款单不能为空")
    @Schema(description = "节点收款单ID列表（b_contract_node_receipt.id），必填，至少一条",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> receiptIds;

    /**
     * 确认附件
     * <p>确认收款必填：至少一份有效文件（fileUrl 非空）；本批单据共用同一份凭证。</p>
     */
    @Valid
    @NotEmpty(message = "确认收款必须上传附件")
    @Schema(description = "确认附件，必填，至少一份；本批单据共用同一份凭证；元素含 fileName/fileUrl/fileSize",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ProofFileDTO> confirmAttachments;

    /**
     * 确认说明
     * <p>当前收款单表无该字段，暂仅接收不落库（与单条确认接口一致）。</p>
     */
    @Size(max = 500, message = "确认说明长度不能超过500字符")
    @Schema(description = "确认说明，非必填，最长500字（当前不落库）")
    private String confirmRemark;
}
