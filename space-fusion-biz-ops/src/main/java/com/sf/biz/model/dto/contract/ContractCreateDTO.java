package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.util.ServiceUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 合同创建DTO
 */
@Schema(description = "合同创建DTO")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class ContractCreateDTO extends BaseDTO {

    /**
     * 合同名称
     */
    @NotBlank(message = "合同名称不能为空")
    @Size(max = 200, message = "合同名称长度不能超过200字符")
    @Schema(description = "合同名称，必填，最长200字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String contractName;

    /**
     * 合同编号
     */
    @NotBlank(message = "合同编号不能为空")
    @Size(max = 100, message = "合同编号长度不能超过100字符")
    @Schema(description = "合同编号，必填，最长100字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String contractNumber;

    /**
     * 对方单位
     */
    @NotBlank(message = "对方单位不能为空")
    @Size(max = 200, message = "对方单位长度不能超过200字符")
    @Schema(description = "对方单位，必填，最长200字", requiredMode = Schema.RequiredMode.REQUIRED)
    private String counterpartyUnit;

    /**
     * 项目合同类型
     * 项目合同类型：项目收款合同（RECEIVABLE）、项目付款合同（EXPENDITURE）
     * 决定合同创建时维护收款节点还是付款节点
     */
    @NotNull(message = "项目合同类型不能为空")
    @Schema(description = "项目合同类型，必填，固定两类：项目收款合同、项目付款合同；决定创建时维护收款节点或付款节点",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private ContractNatureEnum contractNature;

    /**
     * 签署时间
     */
    @NotNull(message = "签署时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "签署时间，必填，格式 yyyy-MM-dd", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate signingDate;

    /**
     * 采购方式
     */
    @Size(max = 100, message = "采购方式长度不能超过100字符")
    @Schema(description = "采购方式，非必填，最长100字")
    private String procurementMethod;

    /**
     * 合同经办人
     */
    @NotNull(message = "合同经办人不能为空")
    @Schema(description = "合同经办人ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractHandlerId;

    /**
     *   是否为系统节点
     */
    @Schema(description = "是否为系统节点")
    private boolean systemNode;

    /**
     * 合同标的列表
     */
    @Valid
    @NotNull
    @Size(min = 1)
    @Schema(description = "合同标的列表，必填，至少一项", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ContractSubjectDTO> subjectList;


    /**
     * 合同标的
     */
    @Schema(description = "合同标的DTO")
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class ContractSubjectDTO extends BaseDTO {


        /**
         * 含税单价
         */
        @DecimalMin(value = ServiceUtil.MIN_AMOUNT)
        @NotNull
        @Schema(description = "含税单价，必填", requiredMode = Schema.RequiredMode.REQUIRED)
        private BigDecimal taxAmount;

        /**
         * 合同税率
         */
        @DecimalMin(value = ServiceUtil.MIN_TAX, message = "合同税率不能小于0")
        @NotNull
        @Schema(description = "合同税率，必填，不能小于0", requiredMode = Schema.RequiredMode.REQUIRED)
        private BigDecimal taxRate;

        /**
         * 标的内容
         */
        @Size(max = 100)
        @NotBlank
        @Schema(description = "标的内容，必填，最长100字", requiredMode = Schema.RequiredMode.REQUIRED)
        private String subjectContent;

        /**
         * 所属项目ID
         */
        @NotNull
        @Schema(description = "所属项目ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long projectId;

        /**
         * 数量
         */
        @Min(value = 1)
        @NotNull
        @Schema(description = "数量，必填，最小为1", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer quantity;

        @Valid
        @NotNull
        @Size(min = 1)
        @Schema(description = "合同节点列表，必填，至少一项", requiredMode = Schema.RequiredMode.REQUIRED)
        private List<ContractSubjectNodeDTO> subjectNodeList;

    }



    /**
     * 合同节点创建DTO
     */

    @Schema(description = "合同节点DTO")
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class ContractSubjectNodeDTO  extends BaseDTO{


        /**
         * 节点ID
         */
        @Schema(description = "节点ID")
        private Long nodeId;

        /**
         * 合同标的ID
         */
        @Schema(description = "合同标的ID")
        private Long contractSubjectId;

        /**
         * 节点名称
         */
        @NotBlank(message = "节点名称不能为空")
        @Size(max = 200, message = "节点名称长度不能超过200字符")
        @Schema(description = "节点名称，必填，最长200字", requiredMode = Schema.RequiredMode.REQUIRED)
        private String nodeName;

        /**
         * 计划时间
         */
        @NotNull(message = "计划时间不能为空")
        @JsonFormat(pattern = "yyyy-MM-dd")
        @Schema(description = "计划时间，必填，格式 yyyy-MM-dd", requiredMode = Schema.RequiredMode.REQUIRED)
        private LocalDate plannedDate;

        /**
         * 节点金额（含税）
         */
        @NotNull(message = "节点金额(含税)不能为空")
        @DecimalMin(value = "0.000001", message = "节点金额(含税)必须大于0.000001")
        @Schema(description = "节点金额（含税），必填，必须大于0.000001", requiredMode = Schema.RequiredMode.REQUIRED)
        private BigDecimal taxNodeAmount;

        /**
         * 实际完成时间
         */
        @JsonFormat(pattern = "yyyy-MM-dd")
        @Schema(description = "实际完成时间，格式 yyyy-MM-dd")
        private LocalDate actualCompletionDate;

        /**
         * 确认人ID
         */
        @NotNull
        @Schema(description = "确认人ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long confirmUserId;

        /**
         * 变更原因
         * <p>仅更新节点时生效；变更计划时间时必填（需求 §4.5.1.4 / F-CTR-10、F-CTR-11）</p>
         */
        @Size(max = 500, message = "变更原因长度不能超过500字符")
        @Schema(description = "变更原因；变更计划时间时必填，最长500字")
        private String changeReason;

        /**
         * 证明材料
         * <p>仅更新节点时生效；收款节点变更计划时间时必填（需求 R23）</p>
         */
        @Valid
        @Schema(description = "证明材料；收款节点变更计划时间时必填")
        private List<ProofFileDTO> proofFiles;

    }
}
