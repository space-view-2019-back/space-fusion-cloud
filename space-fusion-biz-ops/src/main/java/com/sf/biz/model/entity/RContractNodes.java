package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 合同节点信息表
 * </p>
 *
 * @author Wh
 * @since 2025-09-17
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_contract_nodes")
public class RContractNodes implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 节点ID
     */
    private Long nodeId;


    /**
     * 关联的合同ID (外键)
     */
    private Long contractId;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 计划时间
     */
    private LocalDate plannedDate;

    /**
     * 节点金额（含税）
     */
    private BigDecimal nodeAmountIncludingTax= BigDecimal.ZERO;

    /**
     * 发票金额
     */
    private BigDecimal invoiceTotal= BigDecimal.ZERO;


    /**
     * 实际完成时间
     */
    private LocalDate actualCompletionDate;

    /**
     * 是否完成节点发票
     */
    private Boolean completeNodeInvoice = Boolean.FALSE;

    /**
     * 确认节点金额（含税）
     */
    private BigDecimal validNodeAmountIncludingTax  = BigDecimal.ZERO;

    /**
     * 节点收/支时间
     */
    private LocalDate paymentDate;

    /**
     * 节点状态（未完成/已完成且待收款/已完成且待付款/预收/应收/预付/应付/已完成且已结清）
     */
    private ContractNodeStatusEnum nodeStatus = ContractNodeStatusEnum.INCOMPLETE;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;

    /**
     *   钉钉绑定统计
     */
    private String dingCount = StrUtil.EMPTY_JSON;

    /**
     * 收支信息
     */
    private String paymentInfo = ServiceUtil.EMPTY_ARRAY_JSON;

    /**
     * 删除标识
     */
    private DeleteFlagEnum delFlag = DeleteFlagEnum.NORMAL;

    public void dingCountCalc(String dingCode,Boolean isAdd) {
        Map<String,AtomicInteger> dingInfoMap = JacksonUtil.jsonToMap(dingCount, String.class, AtomicInteger.class);
        AtomicInteger atomicInteger = dingInfoMap.computeIfAbsent(dingCode, k -> new AtomicInteger(0));
        if(isAdd){
            atomicInteger.incrementAndGet();
        }else{
            atomicInteger.decrementAndGet();
        }
        this.dingCount = JacksonUtil.toJsonString(dingInfoMap);
        System.out.println(this.dingCount);
    }


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentInfo{
        /**
         * 节点金额（含税）
         */
        @NotNull
        private BigDecimal amount;

        /**
         * 收/支时间
         */
        @NotNull
        private LocalDate date;
    }
}
