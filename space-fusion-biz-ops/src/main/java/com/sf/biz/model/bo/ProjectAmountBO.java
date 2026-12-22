package com.sf.biz.model.bo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 项目金额聚合结果（项目维度）
 * </p>
 * <p>
 * 用于项目列表回填「已收款」与「到期未收款」，金额单位：万元。
 * </p>
 * <p>
 * 口径：
 * <ul>
 *     <li>已收款：节点收款单中「已确认」（{@code confirm_status = 'CONFIRMED'}）的单据金额合计；</li>
 *     <li>到期未收款：计划时间已到（{@code planned_date <= 基准日}）的收款合同节点，
 *         取「节点金额 − 该节点已确认收款额」的净额（下限 0）。</li>
 * </ul>
 * </p>
 *
 * @since 2026-12-22
 */
@Data
public class ProjectAmountBO implements Serializable {

    /**
     * 项目ID
     */
    private Long projectId;

    /**
     * 已收款（万元）
     */
    private BigDecimal receivedAmount;

    /**
     * 到期未收款（万元）
     */
    private BigDecimal dueUnreceivedAmount;
}
