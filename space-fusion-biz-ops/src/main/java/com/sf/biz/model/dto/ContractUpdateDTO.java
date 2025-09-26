package com.sf.biz.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.enums.ContractNatureEnum;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 合同更新DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractUpdateDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同ID不能为空")
    private Long id;

    /**
     * 合同名称
     */
    @NotBlank(message = "合同名称不能为空")
    @Size(max = 200, message = "合同名称长度不能超过200字符")
    private String contractName;

    /**
     * 合同编号
     */
    @NotBlank(message = "合同编号不能为空")
    @Size(max = 100, message = "合同编号长度不能超过100字符")
    private String contractNumber;

    /**
     * 对方单位
     */
    @NotBlank(message = "对方单位不能为空")
    @Size(max = 200, message = "对方单位长度不能超过200字符")
    private String counterpartyUnit;

    /**
     * 总金额(含税)
     */
    @NotNull(message = "总金额(含税)不能为空")
    @DecimalMin(value = "0.01", message = "总金额(含税)必须大于0")
    private BigDecimal totalAmountIncludingTax;

    /**
     * 合同税率
     */
    @NotNull(message = "合同税率不能为空")
    @DecimalMin(value = "0", message = "合同税率不能小于0")
    private BigDecimal taxRate;

    /**
     * 合同标的
     */
    @Size(max = 500, message = "合同标的长度不能超过500字符")
    private String contractSubject;

    /**
     * 合同性质
     */
    @NotNull(message = "合同性质不能为空")
    private ContractNatureEnum contractNature;

    /**
     * 签署时间
     */
    @NotNull(message = "签署时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate signingDate;

    /**
     * 采购方式
     */
    @Size(max = 100, message = "采购方式长度不能超过100字符")
    private String procurementMethod;

    /**
     * 所属项目
     */
    @Size(max = 200, message = "所属项目长度不能超过200字符")
    private String projectName;

    /**
     * 合同经办人ID
     */
    @NotNull(message = "合同经办人不能为空")
    private Long contractHandlerId;

    /**
     * 合同节点列表
     */
    @Valid
    @NotNull(message = "合同节点列表不能为空")
    @Size(min = 1, message = "至少需要一个合同节点")
    private List<ContractNodeUpdateDTO> contractNodes;

    /**
     * 合同节点更新DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContractNodeUpdateDTO {

        /**
         * 节点ID（更新时使用，新增时可为空）
         */
        private Long id;

        /**
         * 节点名称
         */
        @NotBlank(message = "节点名称不能为空")
        @Size(max = 200, message = "节点名称长度不能超过200字符")
        private String nodeName;

        /**
         * 计划时间
         */
        @NotNull(message = "计划时间不能为空")
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate plannedDate;

        /**
         * 节点金额（含税）
         */
        @NotNull(message = "节点金额(含税)不能为空")
        @DecimalMin(value = "0.01", message = "节点金额(含税)必须大于0")
        private BigDecimal nodeAmountIncludingTax;

        /**
         * 实际完成时间
         */
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate actualCompletionDate;

        /**
         * 是否完成节点发票
         */
        private Boolean completeNodeInvoice;

        /**
         * 确认节点金额（含税）
         */
        private BigDecimal validNodeAmountIncludingTax;

        /**
         * 节点收/支时间
         */
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate paymentDate;
    }
}
