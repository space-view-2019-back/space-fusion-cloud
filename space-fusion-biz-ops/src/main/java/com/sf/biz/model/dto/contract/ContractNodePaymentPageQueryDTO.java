package com.sf.biz.model.dto.contract;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.enums.NodePaymentConfirmStatusEnum;
import com.sf.biz.model.enums.NodePaymentSourceEnum;
import com.sf.biz.model.vo.contract.ContractNodePaymentPageVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 节点付款明细分页查询DTO
 * <p>
 * 查询 {@code b_appropriation_request} 付款单明细（含待确认与已确认两类），
 * 支持按节点 / 合同 / 项目 / 节点名称 / 确认状态 / 来源 / 付款日期区间过滤。
 * </p>
 * <p>
 * 数据范围由服务端按登录人决定：管理人员（超管 / 本模块管理员）可查全部；
 * 普通用户仅可查「项目负责人是自己」的项目下的付款单。
 * </p>
 *
 * @since 2026-12-21
 */
@Schema(description = "节点付款明细分页查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodePaymentPageQueryDTO extends Page<ContractNodePaymentPageVO> {

    /**
     * 合同ID
     */
    @Schema(description = "合同ID，非必填")
    private Long contractId;

    /**
     * 合同节点ID
     */
    @Schema(description = "合同节点ID，非必填")
    private Long contractNodeId;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID，非必填")
    private Long projectId;

    /**
     * 节点名称（模糊匹配）
     */
    @Schema(description = "节点名称，模糊匹配，非必填")
    private String nodeName;

    /**
     * 确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认
     */
    @Schema(description = "确认状态：PENDING_CONFIRM-待确认，CONFIRMED-已确认，非必填")
    private NodePaymentConfirmStatusEnum confirmStatus;

    /**
     * 付款单来源：MARKET-登记即已确认，LEADER_REQUEST-负责人发起付款
     */
    @Schema(description = "付款单来源：MARKET-登记即已确认，LEADER_REQUEST-负责人发起付款，非必填")
    private NodePaymentSourceEnum sourceType;

    /**
     * 付款日期起（含）
     */
    @Schema(description = "付款日期起（含），非必填")
    private LocalDate startDate;

    /**
     * 付款日期止（含）
     */
    @Schema(description = "付款日期止（含），非必填")
    private LocalDate endDate;

    /**
     * 项目负责人ID
     * <p>由服务端按登录人写入，前端传值无效</p>
     */
    @Schema(hidden = true)
    private Long projectLeaderId;
}
