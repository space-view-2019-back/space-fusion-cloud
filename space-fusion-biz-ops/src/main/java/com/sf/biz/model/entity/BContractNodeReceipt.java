package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.biz.model.enums.NodeReceiptConfirmStatusEnum;
import com.sf.biz.model.enums.NodeReceiptSourceEnum;
import com.sf.biz.util.ServiceUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 * 节点收款单（收款侧统一收款单据）
 * </p>
 * <p>
 * 两个入口共用同一张表，结果一致（已确认且金额足额后节点置为完成状态）：
 * </p>
 * <ul>
 *     <li>{@code MARKET}：市场部直接登记（原「到款通知单」入口），登记即已确认，节点随即完成</li>
 *     <li>{@code LEADER_REQUEST}：负责人发起请款并上传请款凭证 → 市场部确认收款，节点随即完成</li>
 * </ul>
 * <p>
 * 「已到款金额」口径：仅统计 {@code confirm_status = CONFIRMED} 的单据。
 * </p>
 *
 * @since 2026-12-19
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_contract_node_receipt")
public class BContractNodeReceipt extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 所属项目ID（由合同标的带出，冗余存储便于统计）
     */
    private Long projectId;

    /**
     * 合同ID（必须为项目收款合同）
     */
    private Long contractId;

    /**
     * 合同标的ID
     */
    private Long contractSubjectId;

    /**
     * 合同节点ID（r_contracts_subject_nodes.id）
     */
    private Long contractNodeId;

    /**
     * 来源：MARKET-市场部直接登记，LEADER_REQUEST-负责人发起请款（需市场部确认）
     */
    private NodeReceiptSourceEnum sourceType = NodeReceiptSourceEnum.LEADER_REQUEST;

    /**
     * 收款金额（万元）
     */
    private BigDecimal receiptAmount;

    /**
     * 收款日期
     */
    private LocalDate receiptDate;

    /**
     * 付款单位
     */
    private String payerUnit;

    /**
     * 收款描述
     */
    private String receiptDescription;

    /**
     * 发起附件（JSON 数组，元素为 ProofFileDTO：fileName/fileUrl/fileSize）
     * <p>负责人请款来源发起时必填（请款凭证）；市场部直接登记来源为空</p>
     */
    private String initiateAttachmentInfo = ServiceUtil.EMPTY_ARRAY_JSON;

    /**
     * 确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认
     */
    private NodeReceiptConfirmStatusEnum confirmStatus = NodeReceiptConfirmStatusEnum.PENDING_CONFIRM;

    /**
     * 确认人ID
     */
    private Long confirmUserId;

    /**
     * 确认时间
     */
    private LocalDateTime confirmTime;

    /**
     * 确认附件（JSON 数组，元素为 ProofFileDTO：fileName/fileUrl/fileSize），确认收款必填
     */
    private String confirmAttachmentInfo = ServiceUtil.EMPTY_ARRAY_JSON;
}
