package com.sf.biz.model.bo;

import com.sf.biz.model.dto.contract.ProofFileDTO;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 合同节点历史版本（保存在节点表 history_info 列，JSON 数组，元素为历史版本快照）
 * </p>
 * <p>
 * 每次编辑节点时，把「变更前」的节点信息作为一条历史版本追加到数组末尾。
 * </p>
 *
 * @since 2026-12-18
 */
@Data
public class ContractNodeHistoryBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 计划时间
     */
    private LocalDate plannedDate;

    /**
     * 节点金额（含税），单位：万元
     */
    private BigDecimal taxNodeAmount;

    /**
     * 附件
     */
    private List<ProofFileDTO> attachments;

    /**
     * 变更操作人ID
     */
    private Long changedBy;

    /**
     * 变更时间
     */
    private LocalDateTime changedAt;
}
