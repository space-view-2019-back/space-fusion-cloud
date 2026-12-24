package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.ContractNodeReceiptBatchConfirmDTO;
import com.sf.biz.model.dto.contract.ContractNodeReceiptConfirmDTO;
import com.sf.biz.model.dto.contract.ContractNodeReceiptInitiateDTO;
import com.sf.biz.model.dto.contract.ContractNodeReceiptPageQueryDTO;
import com.sf.biz.model.dto.contract.ReceiptNoticeSaveDTO;
import com.sf.biz.model.entity.BContractNodeReceipt;
import com.sf.biz.model.vo.contract.ContractNodeReceiptPageVO;
import com.sf.biz.model.vo.contract.ContractNodeReceiptPendingVO;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 节点收款单 服务类（收款侧统一收款单据）
 * </p>
 * <p>
 * 两个入口共用同一张表，结果一致（已确认且金额足额后节点置为完成状态）：
 * ① 市场部直接登记（原「到款通知单」{@code saveMarketReceipt}）：登记即已确认，节点随即完成；
 * ② 负责人发起请款 + 市场部确认（{@code initiateReceipt} → {@code confirmReceipt}）：
 * 发起时上传请款凭证，确认时上传确认凭证，确认后节点随即完成。
 * </p>
 *
 * @since 2026-12-19
 */
public interface IContractNodeReceiptService extends IService<BContractNodeReceipt> {

    /**
     * 发起节点收款（负责人发起请款）：生成一条待确认的节点收款单，节点状态此时不变
     *
     * @param initiateDTO  发起收款DTO（含请款凭证附件）
     * @param currentUserId 当前操作人
     * @return 节点收款单ID
     */
    CommonResponse<Long> initiateReceipt(@Valid ContractNodeReceiptInitiateDTO initiateDTO, Long currentUserId);

    /**
     * 确认收款（市场部确认）：确认节点收款单，回写节点累计已收款金额、实际完成时间与确认人，
     * 并在确认金额足额节点含税金额时将节点状态置为完成状态（已结清），未足额则保持待收 / 待付等中间态
     *
     * @param confirmDTO   确认收款DTO（须上传确认附件）
     * @param currentUserId 当前操作人
     * @return 是否确认成功
     */
    CommonResponse<Boolean> confirmReceipt(@Valid ContractNodeReceiptConfirmDTO confirmDTO, Long currentUserId);

    /**
     * 批量确认收款（市场部确认）：一次确认多条待确认收款单，<b>共用同一份确认凭证</b>，
     * 逐单回写确认状态，确认后按节点重算累计已收款金额与节点状态
     *
     * @param batchConfirmDTO 批量确认DTO（收款单ID列表 + 确认附件）
     * @param currentUserId   当前操作人
     * @return 是否确认成功
     */
    CommonResponse<Boolean> confirmReceiptBatch(@Valid ContractNodeReceiptBatchConfirmDTO batchConfirmDTO, Long currentUserId);

    /**
     * 市场部直接登记收款（原「到款通知单」入口）：登记即视为已确认，确认金额足额节点含税金额时节点随即置为完成状态（已结清）
     *
     * @param saveDTO      到款通知单保存DTO
     * @param currentUserId 当前操作人
     * @return 节点收款单ID
     */
    CommonResponse<Long> saveMarketReceipt(@Valid ReceiptNoticeSaveDTO saveDTO, Long currentUserId);

    /**
     * 查询某合同节点下的待确认收款单列表（供「确认收款」弹窗使用）
     * <p>仅管理人员可查询；按发起时间倒序返回</p>
     *
     * @param contractNodeId 合同节点ID
     * @return 待确认收款单列表
     */
    List<ContractNodeReceiptPendingVO> listPendingReceipts(Long contractNodeId);

    /**
     * 分页查询节点收款明细
     * <p>一行 = 一张收款单（含待确认与已确认），带出所属项目 / 合同 / 标的 / 节点信息；
     * 数据范围与节点分页一致：管理人员查全部，普通用户仅查本人负责项目的收款单</p>
     *
     * @param query 查询条件（含分页参数）
     * @return 收款明细分页结果
     */
    Page<ContractNodeReceiptPageVO> listReceiptPage(ContractNodeReceiptPageQueryDTO query);

    /**
     * 按节点重算收款结果与节点状态
     * <p>用于收款单新增、修改、删除后同步节点：累计已收款金额取该节点所有「已确认」收款单合计；
     * 有已确认收款且金额足额节点含税金额时节点置为完成状态（已结清），未足额时按现有状态计算逻辑回退为中间态</p>
     *
     * @param contractNodeId 合同节点ID
     */
    void recalcNodeReceiptState(Long contractNodeId);

    /**
     * 统计节点累计收款金额（含待确认收款单，与额度校验口径一致）
     *
     * @param contractNodeId 合同节点ID
     * @return 累计收款金额（万元）
     */
    BigDecimal sumNodeReceiptAmount(Long contractNodeId);
}
