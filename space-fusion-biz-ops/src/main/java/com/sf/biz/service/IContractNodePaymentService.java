package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.AppropriationRequestSaveDTO;
import com.sf.biz.model.dto.contract.ContractNodePaymentBatchConfirmDTO;
import com.sf.biz.model.dto.contract.ContractNodePaymentConfirmDTO;
import com.sf.biz.model.dto.contract.ContractNodePaymentInitiateDTO;
import com.sf.biz.model.dto.contract.ContractNodePaymentPageQueryDTO;
import com.sf.biz.model.entity.BAppropriationRequest;
import com.sf.biz.model.vo.contract.ContractNodePaymentPageVO;
import com.sf.biz.model.vo.contract.ContractNodePaymentPendingVO;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 节点付款单 服务类（付款侧统一付款单据）
 * </p>
 * <p>
 * 两个入口共用同一张表 {@code b_appropriation_request}，结果一致（已确认且金额足额后节点置为完成状态）：
 * ① 登记即已确认（原「合同经费拨款请示」{@code saveRegisteredPayment}）：登记后节点随即完成；
 * ② 负责人发起付款 + 管理人员确认（{@code initiatePayment} → {@code confirmPayment}）：
 * 发起时上传付款凭证，确认时上传确认凭证，确认后节点随即完成。
 * </p>
 *
 * @since 2026-12-21
 */
public interface IContractNodePaymentService extends IService<BAppropriationRequest> {

    /**
     * 发起节点付款（负责人发起）：生成一条待确认的节点付款单，节点状态此时不变
     *
     * @param initiateDTO   发起付款DTO（含付款凭证附件）
     * @param currentUserId 当前操作人
     * @return 节点付款单ID
     */
    CommonResponse<Long> initiatePayment(@Valid ContractNodePaymentInitiateDTO initiateDTO, Long currentUserId);

    /**
     * 确认节点付款（管理人员确认）：确认节点付款单，回写节点累计已付款金额、实际完成时间与确认人，
     * 并在确认金额足额节点含税金额时将节点状态置为完成状态（已结清），未足额则保持待收 / 待付等中间态
     *
     * @param confirmDTO    确认付款DTO（须上传确认附件）
     * @param currentUserId 当前操作人
     * @return 是否确认成功
     */
    CommonResponse<Boolean> confirmPayment(@Valid ContractNodePaymentConfirmDTO confirmDTO, Long currentUserId);

    /**
     * 批量确认节点付款：一次确认多条待确认付款单，<b>共用同一份确认凭证</b>，
     * 逐单回写确认状态，确认后按节点重算累计已付款金额与节点状态
     *
     * @param batchConfirmDTO 批量确认DTO（付款单ID列表 + 确认附件）
     * @param currentUserId   当前操作人
     * @return 是否确认成功
     */
    CommonResponse<Boolean> confirmPaymentBatch(@Valid ContractNodePaymentBatchConfirmDTO batchConfirmDTO, Long currentUserId);

    /**
     * 登记付款（原「合同经费拨款请示」入口）：登记即视为已确认，确认金额足额节点含税金额时节点随即置为完成状态（已结清）
     *
     * @param saveDTO       登记付款DTO（合同、节点、付款金额、发票类型等）
     * @param currentUserId 当前操作人
     * @return 节点付款单ID
     */
    CommonResponse<Long> saveRegisteredPayment(@Valid AppropriationRequestSaveDTO saveDTO, Long currentUserId);

    /**
     * 查询某合同节点下的待确认付款单列表（供「确认付款」弹窗使用）
     * <p>按发起时间倒序返回</p>
     *
     * @param contractNodeId 合同节点ID
     * @return 待确认付款单列表
     */
    List<ContractNodePaymentPendingVO> listPendingPayments(Long contractNodeId);

    /**
     * 分页查询节点付款明细
     * <p>一行 = 一张付款单（含待确认与已确认），带出所属项目 / 合同 / 标的 / 节点信息；
     * 数据范围与节点分页一致：管理人员查全部，普通用户仅查本人负责项目的付款单</p>
     *
     * @param query 查询条件（含分页参数）
     * @return 付款明细分页结果
     */
    Page<ContractNodePaymentPageVO> listPaymentPage(ContractNodePaymentPageQueryDTO query);

    /**
     * 按节点重算付款结果与节点状态
     * <p>用于付款单新增、修改、删除后同步节点：累计已付款金额取该节点所有「已确认」付款单合计；
     * 有已确认付款且金额足额节点含税金额时节点置为完成状态（已结清），未足额时按现有状态计算逻辑回退为中间态</p>
     *
     * @param contractNodeId 合同节点ID
     */
    void recalcNodePaymentState(Long contractNodeId);

    /**
     * 统计节点累计付款金额（含待确认付款单，与额度校验口径一致）
     *
     * @param contractNodeId 合同节点ID
     * @return 累计付款金额（万元）
     */
    BigDecimal sumNodePaymentAmount(Long contractNodeId);
}
