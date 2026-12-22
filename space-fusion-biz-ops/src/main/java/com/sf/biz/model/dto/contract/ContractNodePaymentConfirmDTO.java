package com.sf.biz.model.dto.contract;

import com.sf.biz.model.dto.BaseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 确认节点付款DTO
 *
 * @since 2026-12-21
 */
@Schema(description = "确认节点付款DTO")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodePaymentConfirmDTO extends BaseDTO {

    /**
     * 节点付款单ID
     */
    @NotNull(message = "付款单不能为空")
    @Schema(description = "节点付款单ID（b_appropriation_request.id），必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long paymentId;

    /**
     * 确认附件
     * <p>确认付款必填：至少一份有效文件（fileUrl 非空）</p>
     */
    @Valid
    @NotEmpty(message = "确认付款必须上传附件")
    @Schema(description = "确认附件，必填，至少一份；元素含 fileName/fileUrl/fileSize",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ProofFileDTO> confirmAttachments;

    /**
     * 确认说明
     */
    @Size(max = 500, message = "确认说明长度不能超过500字符")
    @Schema(description = "确认说明，非必填，最长500字")
    private String confirmRemark;
}
