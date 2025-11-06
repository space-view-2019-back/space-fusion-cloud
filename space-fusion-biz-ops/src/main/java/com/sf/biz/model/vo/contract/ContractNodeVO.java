package com.sf.biz.model.vo.contract;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.biz.model.entity.RContractNodes;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 合同节点信息VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractNodeVO {

    /**
     * 节点主键ID
     */
    private Long id;

    /**
     * 节点ID
     */
    private Long nodeId;

    /**
     * 关联的合同ID
     */
    private Long contractId;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 计划时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate plannedDate;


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
     * 节点金额（含税）
     */
    private BigDecimal nodeAmountIncludingTax;

    /**
     * 确认节点金额（含税）
     */
    private BigDecimal validNodeAmountIncludingTax;

    /**
     * 节点收/支时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate paymentDate;

    /**
     * 节点状态
     */
    private ContractNodeStatusEnum nodeStatus;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 创建人姓名
     */
    private String createdByName;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;

    /**
     * 发票金额
     */
    private BigDecimal invoiceTotal;


    /**
     * 更新人姓名
     */
    private String updatedByName;


    private Map<String, AtomicInteger> dingCountMap;

    private List<RContractNodes.PaymentInfo> paymentInfos;

}
