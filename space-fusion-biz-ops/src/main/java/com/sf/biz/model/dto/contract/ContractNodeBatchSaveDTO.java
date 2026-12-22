package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 合同节点批量保存DTO
 * <p>
 * 节点字段（节点名称、计划完成时间、节点金额、附件）与
 * {@link ContractCreateDTO.ContractSubjectNodeDTO} 完全一致；
 * 额外增加三列业务标识（项目名称、所属合同、合同标的），用于在库中反查合同标的。
 * 仅新增，不支持更新已有节点。
 * </p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Schema(description = "合同节点批量保存DTO")
@Data
public class ContractNodeBatchSaveDTO {

    /**
     * 项目名称（可填项目名称或项目代号）
     */
    @NotBlank(message = "项目名称不能为空")
    @Schema(description = "项目名称（可填项目名称或项目代号），必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private String projectName;

    /**
     * 所属合同（可填合同名称或合同编号）
     */
    @NotBlank(message = "所属合同不能为空")
    @Schema(description = "所属合同（可填合同名称或合同编号），必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private String contractName;

    /**
     * 合同标的
     */
    @NotBlank(message = "合同标的不能为空")
    @Schema(description = "合同标的，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private String subjectContent;

    /**
     * 节点名称
     */
    @NotBlank(message = "节点名称不能为空")
    @Size(max = 200, message = "节点名称长度不能超过200字符")
    @Schema(description = "节点名称，必填，最长200字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nodeName;

    /**
     * 计划完成时间
     */
    @NotNull(message = "计划完成时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "计划完成时间，必填，格式 yyyy-MM-dd", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate plannedDate;

    /**
     * 节点金额（含税），单位：万元
     */
    @NotNull(message = "合同节点金额(含税)不能为空")
    @DecimalMin(value = "0.000001", message = "合同节点金额(含税)必须大于0.000001")
    @Schema(description = "合同节点金额（含税），单位：万元，必填，必须大于0.000001", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal taxNodeAmount;

    /**
     * 附件
     * <p>Excel 导入不带附件，新增节点附件非必填。</p>
     */
    @Valid
    @Schema(description = "附件；元素含 fileName/fileUrl/fileSize，新增节点非必填")
    private List<ProofFileDTO> attachments;

}
