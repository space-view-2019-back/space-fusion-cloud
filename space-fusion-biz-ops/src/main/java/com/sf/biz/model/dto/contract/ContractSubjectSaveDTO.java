package com.sf.biz.model.dto.contract;

import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.util.ServiceUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 合同标的新增/编辑DTO
 * <p>
 * 用于单独保存某个已存在合同下的合同标的（及其节点），不涉及合同主表；
 * 标的ID为空视为新增，有值视为编辑（编辑时须属于所传合同）。
 * </p>
 */
@Schema(description = "合同标的新增/编辑DTO")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class ContractSubjectSaveDTO extends BaseDTO {

    /**
     * 所属合同ID
     */
    @NotNull(message = "所属合同ID不能为空")
    @Schema(description = "所属合同ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractId;

    /**
     * 含税单价
     */
    @DecimalMin(value = ServiceUtil.MIN_AMOUNT, message = "含税单价必须大于0.000001")
    @NotNull(message = "含税单价不能为空")
    @Schema(description = "含税单价，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal taxAmount;

    /**
     * 合同税率
     */
    @DecimalMin(value = ServiceUtil.MIN_TAX, message = "合同税率不能小于0")
    @NotNull(message = "合同税率不能为空")
    @Schema(description = "合同税率，必填，不能小于0", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal taxRate;

    /**
     * 标的内容
     */
    @NotBlank(message = "标的内容不能为空")
    @Size(max = 100, message = "标的内容长度不能超过100字符")
    @Schema(description = "标的内容，必填，最长100字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String subjectContent;

    /**
     * 所属项目ID
     */
    @NotNull(message = "所属项目ID不能为空")
    @Schema(description = "所属项目ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long projectId;

    /**
     * 数量
     */
    @Min(value = 1, message = "数量不能小于1")
    @NotNull(message = "数量不能为空")
    @Schema(description = "数量，必填，最小为1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer quantity;

    /**
     * 合同节点列表
     */
    @Valid
    @NotNull(message = "合同节点列表不能为空")
    @Size(min = 1, message = "合同节点列表至少一项")
    @Schema(description = "合同节点列表，必填，至少一项；节点ID为空视为新增节点，节点ID有值视为编辑节点（须属于当前标的）",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ContractCreateDTO.ContractSubjectNodeDTO> subjectNodeList;

}
