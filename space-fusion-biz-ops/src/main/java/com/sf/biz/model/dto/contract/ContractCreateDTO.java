package com.sf.biz.model.dto.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.util.ServiceUtil;
import jakarta.validation.constraints.*;
import lombok.*;

import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 合同创建DTO
 */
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
     * 合同经办人ID
     */
    @NotNull(message = "合同经办人不能为空")
    private Long contractHandlerId;

    /**
     *   是否为系统节点
     */
    private boolean systemNode;

    /**
     * 合同标的列表
     */
    @Valid
    @NotNull
    @Size(min = 1)
    private List<ContractSubjectDTO> subjectList;


    /**
     * 合同标的
     */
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
        private BigDecimal taxAmount;

        /**
         * 合同税率
         */
        @DecimalMin(value = ServiceUtil.MIN_TAX, message = "合同税率不能小于0")
        @NotNull
        private BigDecimal taxRate;

        /**
         * 标的内容
         */
        @Size(max = 100)
        @NotBlank
        private String subjectContent;

        /**
         * 所属项目ID
         */
        @NotNull
        private Long projectId;

        /**
         * 数量
         */
        @Min(value = 1)
        @NotNull
        private Integer quantity;

        @Valid
        @NotNull
        @Size(min = 1)
        private List<ContractSubjectNodeDTO> subjectNodeList;

    }



    /**
     * 合同节点创建DTO
     */

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class ContractSubjectNodeDTO  extends BaseDTO{


        /**
         * 节点ID
         */
        private Long nodeId;

        /**
         * 合同标的ID
         */
        private Long contractSubjectId;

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
        @DecimalMin(value = "0.000001", message = "节点金额(含税)必须大于0.000001")
        private BigDecimal taxNodeAmount;

        /**
         * 实际完成时间
         */
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate actualCompletionDate;

        /**
         * 确认人ID
         */
        @NotNull
        private Long confirmUserId;

    }
}
