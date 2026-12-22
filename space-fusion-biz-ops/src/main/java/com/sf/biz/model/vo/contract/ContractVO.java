package com.sf.biz.model.vo.contract;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.model.bo.ContractNodeHistoryBO;
import com.sf.biz.model.dto.contract.ProofFileDTO;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 合同信息VO
 */
@Schema(description = "合同信息VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractVO extends BaseDTO {

    /**
     * 合同名称
     */
    @Schema(description = "合同名称")
    private String contractName;

    /**
     * 合同编号
     */
    @Schema(description = "合同编号")
    private String contractNumber;

    /**
     * 对方单位
     */
    @Schema(description = "对方单位")
    private String counterpartyUnit;

    /**
     * 项目合同类型：项目收款合同（RECEIVABLE）、项目付款合同（EXPENDITURE）
     */
    @Schema(description = "项目合同类型：项目收款合同、项目付款合同")
    private ContractNatureEnum contractNature;

    /**
     * 签署时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "签署时间，格式 yyyy-MM-dd")
    private LocalDate signingDate;

    /**
     * 采购方式
     */
    @Schema(description = "采购方式")
    private String procurementMethod;

    /**
     * 合同经办人ID
     */
    @Schema(description = "合同经办人ID")
    private Long contractHandlerId;

    /**
     * 是否为系统节点
     */
    @Schema(description = "是否为系统节点")
    private boolean systemNode;


    /**
     * 总金额(含税)
     */
    @Schema(description = "总金额（含税）")
    private BigDecimal taxTotalAmount;


    /**
     * 总金额(未税)
     */
    @Schema(description = "总金额（未税）")
    private BigDecimal totalAmount;

    /**
     * 合同税率
     */
    @Schema(description = "合同税率集合")
    private Set<BigDecimal> taxRates = new LinkedHashSet<>();

    /**
     * 合同项目
     */
    @Schema(description = "合同项目名称集合")
    private Set<String> projectNames = new LinkedHashSet<>();

    /**
     *  完成率
     */
    @Schema(description = "完成率")
    private BigDecimal  accumulatedRatio;


    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    protected LocalDateTime updatedAt;

    /**
     * 项目编号集合（合同标的关联项目的项目编号）
     */
    @Schema(description = "项目编号集合")
    private List<String> projectNumbers;

    /**
     * 所属部门ID集合（合同标的关联项目的责任部门）
     */
    @Schema(description = "所属部门ID集合")
    private List<Long> deptIdList;

    /**
     * 所属部门名称集合
     */
    @Schema(description = "所属部门名称集合")
    private List<String> deptNames;

    /**
     * 合同标的列表
     */
    @Schema(description = "合同标的列表")
    private List<ContractSubjectVO> subjectList;

    /**
     * 节点确认金额（含税）
     */
    @Schema(description = "节点确认金额（含税）")
    private BigDecimal taxValidNodeAmount;

    public void addTaxRate(BigDecimal taxRate) {
        taxRates.add(taxRate);
    }

    public void addProjectName(String projectName) {
        projectNames.add(projectName);
    }


    /**
     * 合同标的
     */
    @Schema(description = "合同标的VO")
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class ContractSubjectVO extends BaseDTO {

        /**
         * 含税单价
         */
        @Schema(description = "含税单价")
        private BigDecimal taxAmount;

        /**
         * 含税
         */
        @Schema(description = "含税总额")
        private BigDecimal amount;

        /**
         * 合同税率
         */
        @Schema(description = "合同税率")
        private BigDecimal taxRate;

        /**
         * 标的内容
         */
        @Schema(description = "标的内容")
        private String subjectContent;

        /**
         * 所属项目ID
         */
        @Schema(description = "所属项目ID")
        private Long projectId;

        /**
         * 所属项目名称
         */
        @Schema(description = "所属项目名称")
        private String projectName;

        /**
         * 数量
         */
        @Schema(description = "数量")
        private Integer quantity;

        /**
         * 更新时间
         */
        @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
        @Schema(description = "更新时间")
        protected LocalDateTime updatedAt;


        @Schema(description = "合同节点列表")
        private List<ContractSubjectNodeVO> subjectNodeList;


        /**
         * 节点确认金额（含税）
         */
        @Schema(description = "节点确认金额（含税）")
        private BigDecimal taxValidNodeAmount;

    }


    /**
     * 合同节点创建DTO
     */

    @Schema(description = "合同节点VO")
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = true)
    public static class ContractSubjectNodeVO extends BaseDTO {


        /**
         * 节点ID
         */
        @Schema(description = "节点ID")
        private Long nodeId;

        /**
         * 节点名称
         */
        @Schema(description = "节点名称")
        private String nodeName;

        /**
         * 计划时间
         */
        @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
        @Schema(description = "计划时间，格式 yyyy-MM-dd")
        private LocalDate plannedDate;


        /**
         * 节点金额（含税）
         */
        @Schema(description = "节点金额（含税）")
        private BigDecimal taxNodeAmount;

        /**
         * 节点确认金额（含税）
         */
        @Schema(description = "节点确认金额（含税）")
        private BigDecimal taxValidNodeAmount;

        /**
         * 实际完成时间
         */
        @JsonFormat(pattern = DatePattern.NORM_DATE_PATTERN)
        @Schema(description = "实际完成时间，格式 yyyy-MM-dd")
        private LocalDate actualCompletionDate;

        /**
         * 节点状态
         */
        @Schema(description = "节点状态")
        private ContractNodeStatusEnum nodeStatus;


        /**
         * 更新时间
         */
        @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
        @Schema(description = "更新时间")
        protected LocalDateTime updatedAt;

        /**
         * 确认人ID
         */
        @Schema(description = "确认人ID")
        private Long confirmUserId;

        /**
         * 是否完成节点发票
         */
        @Schema(description = "是否完成节点发票")
        private Boolean completeNodeInvoice;

        /**
         * 发票金额
         */
        @Schema(description = "发票金额")
        private BigDecimal invoiceTotal;

        @Schema(description = "钉钉实例计数信息")
        private Map<String, AtomicInteger> dingCountMap;

        @Schema(description = "付款明细")
        private List<RContractsSubjectNodes.PaymentInfo> paymentInfos;

        /**
         * 附件
         */
        @Schema(description = "附件")
        private List<ProofFileDTO> attachments;

        /**
         * 历史版本
         */
        @Schema(description = "历史版本，按时间正序；每次编辑节点追加一条变更前快照")
        private List<ContractNodeHistoryBO> history;

    }
}
