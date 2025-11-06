package com.sf.biz.model.vo.receivable;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.entity.RContractNodes;
import com.sf.biz.model.entity.RReceivableSchemeNode;
import com.sf.biz.model.entity.RRevenueSchemeNode;
import com.sf.biz.util.CalcUtil;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * 合同创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchemeQueryVO {

    /**
     * ID
     */
    private Long id;

    /**
     * 计划名称
     */
    private String schemeName;


    /**
     * 计划完成时间
     */
    private LocalDate schemeEndDate;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 最后更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 最后更新人
     */
    private Long updatedBy;


    /**
     * 版本ID
     */
    private Long versionId;

    /**
     * 请求ID
     */
    private Long requestId;

    /**
     * 流程ID
     */
    private Long processId;


    /**
     * 审批状态
     */
    private SfProcessStatusEnum processStatus;

    /**
     * 流程锁定
     */
    private boolean processLock;

    /**
     * 节点列表
     */
    private List<SchemeNodeVo> contractNodes;


    /**
     * 合同节点创建DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SchemeNodeVo {

        @NotNull
        private Long id;

        /**
         * 项目ID
         */
        @NotNull
        private Long projectId;


        /**
         * 项目ID
         */
        @NotNull
        private Long contractId;

        /**
         * 项目ID
         */
        @NotNull
        private Long contractNodeId;


        /**
         * 收款节点名称
         */
        private String nodeName;

        /**
         * 收款节点金额
         */
        private BigDecimal nodeAmount;

        /**
         * 原计划到款时间
         */
        private LocalDate plannedDate;

        /**
         * 已到款金额
         */
        private BigDecimal actualAmount;

        /**
         * 实际到款时间
         */
        private LocalDate actualDate;

        /**
         * 实际到款差额=实际到款金额-计划到款金额
         */
        private BigDecimal actualSubAmount;

        /**
         * 实际相差天数 = =实际到款时间-计划到款时间（负数表示提前到款）
         */
        private Long actualSubDay;

        /**
         * 合同编号
         */
        private String contractNumber;

        /**
         * 项目编号
         */
        private String projectNumber;


        /**
         * 版本ID
         */
        private Long versionId;


        /**
         * 最后更新时间
         */
        private LocalDateTime updatedAt;

    }

    public static SchemeNodeVo makeNodeVo(RReceivableSchemeNode node, Map<Long, RContractNodes> contractNodes, Map<Long, String> contracts, Map<Long, String> projects) {
        SchemeNodeVo vo = new SchemeNodeVo();
        vo.setNodeAmount(node.getNodeAmount());
        vo.setId(node.getId());
        node.setUpdatedAt(ObjectUtil.isNotEmpty(node.getUpdatedAt()) ? node.getUpdatedAt():node.getCreatedAt());
        vo.setVersionId(node.getVersionId());
        vo.setProjectId(node.getProjectId());
        vo.setContractId(node.getContractId());
        vo.setContractNodeId(node.getContractNodeId());
        vo.setProjectNumber(projects.get(node.getProjectId()));
        vo.setContractNumber(contracts.get(node.getContractId()));
        RContractNodes contractNode   = contractNodes.get(node.getContractNodeId());
        vo.setNodeName(contractNode.getNodeName());
        vo.setNodeAmount(contractNode.getNodeAmountIncludingTax());
        vo.setPlannedDate(contractNode.getPlannedDate());
        vo.setActualAmount(contractNode.getInvoiceTotal());

        List<RContractNodes.PaymentInfo> paymentInfos = JacksonUtil.jsonToList(contractNode.getPaymentInfo(), RContractNodes.PaymentInfo.class);
        if(CollectionUtil.isNotEmpty(paymentInfos)){
            RContractNodes.PaymentInfo lastPaymentInfo  =  paymentInfos.getLast();
            vo.setActualDate(lastPaymentInfo.getDate());
            vo.setActualSubDay(LocalDateTimeUtil.between(vo.getActualDate().atStartOfDay(),vo.getPlannedDate().atStartOfDay(), ChronoUnit.DAYS));
        }
        vo.setActualSubAmount(CalcUtil.saveScale6(
                contractNode.getInvoiceTotal().subtract(contractNode.getNodeAmountIncludingTax())
        ));
        return vo;
    }

}
