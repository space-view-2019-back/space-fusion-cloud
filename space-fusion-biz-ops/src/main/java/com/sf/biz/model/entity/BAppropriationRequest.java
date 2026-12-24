package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.biz.model.enums.NodePaymentConfirmStatusEnum;
import com.sf.biz.model.enums.NodePaymentSourceEnum;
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
 * 合同经费拨款请示（付款侧统一付款单据）
 * </p>
 * <p>
 * 两个入口共用同一张表，结果一致（已确认且金额足额后节点置为完成状态）：
 * </p>
 * <ul>
 *     <li>{@code MARKET}：登记即已确认（原「合同经费拨款请示」入口），登记后节点随即完成</li>
 *     <li>{@code LEADER_REQUEST}：负责人发起付款并上传付款凭证 → 管理人员确认付款，节点随即完成</li>
 * </ul>
 * <p>
 * 「已付款金额」口径：仅统计 {@code confirm_status = CONFIRMED} 的单据。
 * </p>
 *
 * @since 2026-11-13
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_appropriation_request")
public class BAppropriationRequest extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 所属项目ID（由合同标的带出，冗余存储便于统计）
     */
    private Long projectId;

    /**
     * 合同ID（必须为项目付款合同）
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
     * 本次拨款金额（万元）
     */
    private BigDecimal appropriationAmount;

    /**
     * 发票类型（字典维护）
     */
    private String invoiceType;

    /**
     * 税率（%）
     */
    private BigDecimal taxRate;

    /**
     * 拨款描述
     */
    private String appropriationDescription;

    /**
     * 来源：MARKET-登记即已确认，LEADER_REQUEST-负责人发起付款（需管理人员确认）
     */
    private NodePaymentSourceEnum sourceType = NodePaymentSourceEnum.MARKET;

    /**
     * 确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认
     */
    private NodePaymentConfirmStatusEnum confirmStatus = NodePaymentConfirmStatusEnum.CONFIRMED;

    /**
     * 付款日期
     */
    private LocalDate paymentDate;

    /**
     * 收款单位（对方单位）
     * <p>付款侧对称字段，对应收款侧的 payer_unit（付款单位）</p>
     */
    private String payeeUnit;

    /**
     * 发起附件（JSON 数组，元素为 ProofFileDTO：fileName/fileUrl/fileSize）
     * <p>负责人发起付款来源发起时必填（付款凭证）；登记即已确认来源为空</p>
     */
    private String initiateAttachmentInfo = ServiceUtil.EMPTY_ARRAY_JSON;

    /**
     * 确认附件（JSON 数组，元素为 ProofFileDTO：fileName/fileUrl/fileSize），确认付款必填
     */
    private String confirmAttachmentInfo = ServiceUtil.EMPTY_ARRAY_JSON;

    /**
     * 确认人ID
     */
    private Long confirmUserId;

    /**
     * 确认时间
     */
    private LocalDateTime confirmTime;

}
