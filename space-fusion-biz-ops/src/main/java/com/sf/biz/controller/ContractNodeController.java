package com.sf.biz.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.vo.contract.ContractNodeChangeRecordVO;
import com.sf.biz.model.vo.contract.ContractNodeFundImportResultVO;
import com.sf.biz.model.vo.contract.ContractNodeFundImportRowVO;
import com.sf.biz.model.vo.contract.ContractNodeFundPageVO;
import com.sf.biz.model.vo.contract.ContractNodeImportRowVO;
import com.sf.biz.model.vo.contract.ContractNodePageVO;
import com.sf.biz.model.vo.contract.ContractNodeProgressVO;
import com.sf.biz.model.vo.contract.ContractNodeReceiptPageVO;
import com.sf.biz.model.vo.contract.ContractNodeReceiptPendingVO;
import com.sf.biz.model.vo.contract.ContractNodePaymentPageVO;
import com.sf.biz.model.vo.contract.ContractNodePaymentPendingVO;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.service.IBContractNodeChangeRecordService;
import com.sf.biz.service.IBContractNodeProgressService;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IContractNodeFundImportService;
import com.sf.biz.service.IContractNodeImportService;
import com.sf.biz.service.IContractNodePaymentService;
import com.sf.biz.service.IContractNodeReceiptService;
import com.sf.biz.service.IRContractsSubjectNodesService;
import com.sf.biz.service.IRContractsSubjectService;
import com.sf.biz.util.CalcUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;


/**
 * 合同节点相关接口
 */
@Tag(name = "contractNodeController", description = "合同节点相关接口，包括节点保存、删除、详情、分页查询、变更记录、收付款及钉钉关联等操作")
@Slf4j
@RestController
@RequestMapping("/contract/node")
@SatPermission(apiDesc = "合同节点相关接口")
@RequiredArgsConstructor
@Validated
public class ContractNodeController {

    @Autowired
    private IBProjectsService projectsService;

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IRContractsSubjectNodesService contractNodesService;

    @Autowired
    private IRContractsSubjectService contractsSubjectService;

    @Autowired
    private IBContractNodeChangeRecordService contractNodeChangeRecordService;

    @Autowired
    private IBContractNodeProgressService contractNodeProgressService;

    @Autowired
    private IContractNodeReceiptService contractNodeReceiptService;

    @Autowired
    private IContractNodePaymentService contractNodePaymentService;

    @Autowired
    private IContractNodeImportService contractNodeImportService;

    @Autowired
    private IContractNodeFundImportService contractNodeFundImportService;

    /**
     * 合同节点保存
     *
     * @return 是否更新成功
     */
    @SatPermission(apiDesc = "合同节点保存")
    @Operation(summary = "合同节点保存",
            description = "新增或更新合同节点信息；节点信息仅含节点名称、计划时间、节点金额（含税，单位：万元）、附件（attachments）；"
                    + "编辑节点时附件必填，且会把变更前的节点信息追加为一条历史版本；更新时写入节点变更记录")
    @PostMapping("/save")
    public CommonResponse<Boolean> saveContractNode(@Valid @RequestBody ContractCreateDTO.ContractSubjectNodeDTO contractNodeSaveDTO) {
        log.info("开始更新合同节点，节点ID：{}", contractNodeSaveDTO.getId());
        Boolean result = contractsService.saveContractNode(contractNodeSaveDTO, SpaceFusionStpUtil.getLoginId());
        return CommonResponse.success(result);
    }

    /**
     * 合同节点导入解析（不落库）
     * <p>
     * 模板列：序号、项目名称、所属合同、合同标的、节点名称、计划完成时间、合同节点金额（万元）。
     * 解析时按「项目名称 + 所属合同 + 合同标的」在库中反查合同标的，逐行返回匹配到的合同标的ID与错误信息。
     * </p>
     *
     * @param file 合同节点导入模板
     * @return 逐行解析数据，节点字段与合同节点保存DTO一致
     */
    @SatPermission(apiDesc = "合同节点导入解析")
    @Operation(summary = "合同节点导入解析",
            description = "解析合同节点导入模板，按行返回节点数据（节点名称、计划完成时间、节点金额、附件），"
                    + "并按「项目名称 + 所属合同 + 合同标的」反查库中已有的合同标的，返回匹配到的合同标的ID与行错误信息；不落库")
    @PostMapping("/import")
    public CommonResponse<List<ContractNodeImportRowVO>> importContractNodes(
            @Parameter(description = "合同节点导入模板", required = true) @RequestParam("file") MultipartFile file) {
        log.info("开始解析合同节点导入文件：{}", file.getOriginalFilename());
        return CommonResponse.success(contractNodeImportService.parse(file));
    }

    /**
     * 合同节点收付款实绩导入解析（不落库）
     * <p>
     * 模板「收付款实绩导入」工作表，一行一条收 / 付款实绩；收款行要求「项目收款合同」，
     * 付款行要求「项目付款合同」且必须填写发票类型。
     * 解析时按「项目 + 合同 + 合同标的 + 节点名称」反查库中已有的合同标的与合同节点，
     * 逐行返回匹配结果与错误信息。
     * </p>
     *
     * @param file 收付款实绩导入模板
     * @return 逐行解析数据
     */
    @SatPermission(apiDesc = "合同节点收付款实绩导入解析")
    @Operation(summary = "合同节点收付款实绩导入解析",
            description = "解析收付款实绩导入模板，按行返回收/付款实绩数据（类型、金额、收/付款日期、付款单位、描述），"
                    + "并按「项目 + 合同 + 合同标的 + 节点名称」反查库中已有的合同标的与合同节点，"
                    + "返回匹配到的合同标的ID、合同节点ID与行错误信息；不落库")
    @PostMapping("/fund/import")
    public CommonResponse<List<ContractNodeFundImportRowVO>> importContractNodeFunds(
            @Parameter(description = "收付款实绩导入模板", required = true) @RequestParam("file") MultipartFile file) {
        log.info("开始解析合同节点收付款实绩导入文件：{}", file.getOriginalFilename());
        return CommonResponse.success(contractNodeFundImportService.parse(file));
    }

    /**
     * 合同节点收付款实绩批量保存
     * <p>
     * 逐行校验，校验不通过的行跳过并计入失败明细，不阻断其余行落库；
     * 收款行落「节点收款单」（市场部直接登记来源，登记即已确认），并自动回写节点。
     * </p>
     *
     * @param rows 收付款实绩行数组（结构与导入解析返回的元素一致）
     * @return 导入结果（成功数、失败数与失败明细）
     */
    @SatPermission(apiDesc = "合同节点收付款实绩批量保存")
    @Operation(summary = "合同节点收付款实绩批量保存",
            description = "批量保存收/付款实绩；收款行落到节点收款单、付款行落到节点付款单（均为登记即已确认）并回写节点；"
                    + "逐行校验，失败行跳过并返回失败明细，不阻断其余行；仅管理人员可操作")
    @PostMapping("/fund/batchSave")
    public CommonResponse<ContractNodeFundImportResultVO> batchSaveContractNodeFunds(
            @RequestBody List<ContractNodeFundImportRowVO> rows) {
        log.info("合同节点收付款实绩批量保存，共：{} 条", rows == null ? 0 : rows.size());
        return CommonResponse.success(contractNodeFundImportService.batchSave(rows, SpaceFusionStpUtil.getLoginId()));
    }

    /**
     * 合同节点批量保存（仅新增）
     * <p>
     * 节点字段与 {@code /contract/node/save} 一致；额外传「项目名称、所属合同、合同标的」用于反查合同标的。
     * 任一行校验或匹配失败则整批不落库。
     * </p>
     *
     * @param nodeList 合同节点列表
     * @return 是否全部保存成功
     */
    @SatPermission(apiDesc = "合同节点批量保存")
    @Operation(summary = "合同节点批量保存",
            description = "批量新增合同节点；节点字段（节点名称、计划完成时间、节点金额、附件）与合同节点保存一致，"
                    + "并按「项目名称 + 所属合同 + 合同标的」反查库中已有的合同标的；任一行失败整批不落库；仅新增，不支持更新已有节点")
    @PostMapping("/batchSave")
    public CommonResponse<Boolean> batchSaveContractNodes(
            @RequestBody @Valid List<@Valid ContractNodeBatchSaveDTO> nodeList) {
        log.info("开始批量保存合同节点，共：{} 条", nodeList == null ? 0 : nodeList.size());
        return CommonResponse.success(contractNodeImportService.batchSave(nodeList, SpaceFusionStpUtil.getLoginId()));
    }

    /**
     * 分页查询合同节点变更记录（只读历史）
     *
     * @param pageQueryDTO 分页查询DTO
     * @return 变更记录分页结果
     */
    @SatPermission(apiDesc = "合同节点变更记录分页查询")
    @Operation(summary = "合同节点变更记录分页查询",
            description = "按合同/节点/变更动作/变更时间等条件分页查询节点变更记录，含变更前后值、证明材料、审批意见")
    @PostMapping("/changeRecord/page")
    public CommonResponse<Page<ContractNodeChangeRecordVO>> pageNodeChangeRecord(
            @Valid @RequestBody ContractNodeChangeRecordPageQueryDTO pageQueryDTO) {
        return CommonResponse.success(contractNodeChangeRecordService.listPage(pageQueryDTO));
    }

    /**
     * 查询指定合同节点的变更记录（节点行「变更记录」使用）
     *
     * @param contractNodeId 合同节点ID
     * @return 变更记录列表，按变更时间倒序
     */
    @SatPermission(apiDesc = "合同节点变更记录查询")
    @Operation(summary = "合同节点变更记录查询", description = "按合同节点ID查询该节点的全部变更记录，按变更时间倒序")
    @PostMapping("/changeRecord/list")
    public CommonResponse<List<ContractNodeChangeRecordVO>> listNodeChangeRecord(@RequestParam Long contractNodeId) {
        return CommonResponse.success(contractNodeChangeRecordService.listByNodeId(contractNodeId));
    }

    /**
     * 删除合同节点
     *
     * @param contractNodeDeleteDTO 合同节点删除DTO
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除合同节点")
    @Operation(summary = "删除合同节点", description = "根据节点ID删除合同节点")
    @PostMapping("/delete")
    public CommonResponse<Boolean> deleteContractNode(@Valid @RequestBody ContractNodeDeleteDTO contractNodeDeleteDTO) {
        log.info("删除合同节点，节点ID：{}", contractNodeDeleteDTO.getNodeId());
        contractsService.deleteContractNode(contractNodeDeleteDTO.getNodeId());
        return CommonResponse.success();

    }

    /**
     * 获取合同节点详情
     *
     * @param contractNodeDetailQueryDTO 合同节点详情查询DTO
     * @return 节点详情
     */
    @SatPermission(apiDesc = "获取合同节点详情")
    @Operation(summary = "获取合同节点详情", description = "根据节点ID查询合同节点详情")
    @PostMapping("/detail")
    public CommonResponse<ContractVO.ContractSubjectNodeVO> getContractNodeDetail(@Valid @RequestBody ContractNodeDetailQueryDTO contractNodeDetailQueryDTO) {
        log.info("获取合同节点详情，节点ID：{}", contractNodeDetailQueryDTO.getNodeId());
        return CommonResponse.success(contractsService.getContractNodeDetail(contractNodeDetailQueryDTO.getNodeId()));
    }

    /**
     * 合同节点分页列表（含项目负责人）
     * <p>
     * 数据范围：管理人员（超管 / 本模块管理员）可查全部节点；
     * 普通用户仅可查「项目负责人是自己」的项目下的合同节点。
     * </p>
     *
     * @param contractNodePageQueryDTO 合同节点分页查询DTO
     * @return 节点分页列表
     */
    @SatPermission(apiDesc = "合同节点分页列表")
    @Operation(summary = "合同节点分页列表",
            description = "分页查询合同节点列表，节点中带出项目负责人（projectLeaderId/projectLeaderName）；"
                    + "支持按是否逾期（overdue）过滤：true-仅逾期节点，false-仅未逾期节点，不传-全部；"
                    + "支持按计划时间区间（plannedDateStart/plannedDateEnd，含边界）过滤；"
                    + "支持按结清状态（settled）过滤：true-仅无剩余金额的节点，false-仅仍有剩余金额的节点（口径为节点金额减已确认收付款额，非节点状态），不传-全部；"
                    + "管理人员可查全部节点，普通用户仅可查本人负责项目的节点")
    @PostMapping("/page")
    public CommonResponse<Page<ContractNodePageVO>> listContractNodePage(@Valid @RequestBody ContractNodePageQueryDTO contractNodePageQueryDTO) {
        log.info("分页查询合同节点列表");
        return CommonResponse.success(contractsService.listContractNodePage(contractNodePageQueryDTO));
    }

    /**
     * 已收款 / 已付款合同节点分页列表（节点维度）
     * <p>
     * 收款口径：节点收款单中「已确认」的单据（市场部登记 / 负责人请款确认），年份按<b>收款日期</b>筛选；
     * 付款口径：合同经费拨款请示登记，年份按<b>付款日期</b>筛选。
     * </p>
     * <p>
     * 数据范围：管理人员（超管 / 本模块管理员）可查全部节点；
     * 普通用户仅可查「项目负责人是自己」的项目下的合同节点。
     * </p>
     *
     * @param contractNodeFundPageQueryDTO 查询DTO
     * @return 节点分页列表
     */
    @SatPermission(apiDesc = "已收款/已付款节点分页列表")
    @Operation(summary = "已收款/已付款节点分页列表",
            description = "按合同类型（RECEIVABLE-已收款，EXPENDITURE-已付款）分页查询已发生收/付款实绩的合同节点，"
                    + "带出实绩金额、笔数、日期与是否足额结清，支持按年份筛选；"
                    + "管理人员可查全部，普通用户仅可查本人负责项目的节点")
    @PostMapping("/fund/page")
    public CommonResponse<Page<ContractNodeFundPageVO>> listContractNodeFundPage(@Valid @RequestBody ContractNodeFundPageQueryDTO contractNodeFundPageQueryDTO) {
        log.info("分页查询已收款/已付款合同节点列表");
        return CommonResponse.success(contractsService.listContractNodeFundPage(contractNodeFundPageQueryDTO));
    }

    /**
     * 合同节点关联钉钉实例
     *
     * @param contractNodeJoinDingDTO 合同节点关联钉钉实例DTO
     * @return 节点状态计算结果
     */
    @SatPermission(apiDesc = "合同节点关联钉钉实例")
    @Operation(summary = "合同节点关联钉钉实例", description = "将合同节点关联到钉钉审批流程实例，并返回节点状态计算结果")
    @PostMapping("/joinDing")
    public CommonResponse<Boolean> nodeJoinDing(@Valid @RequestBody ContractNodeJoinDingDTO contractNodeJoinDingDTO) {
        log.info("合同节点关联钉钉实例，合同节点ID：{}", contractNodeJoinDingDTO.getContractNodeID());
        return contractNodesService.nodeJoinDing(contractNodeJoinDingDTO);
    }

    /**
     * 合同节点取消关联钉钉实例
     *
     * @param contractNodeJoinDingDTO 合同节点取消关联钉钉实例DTO
     * @return 节点状态计算结果
     */
    @SatPermission(apiDesc = "合同节点取消关联钉钉实例")
    @Operation(summary = "合同节点取消关联钉钉实例", description = "取消合同节点与钉钉审批流程实例的关联，并返回节点状态计算结果")
    @PostMapping("/cancelJoinDing")
    public CommonResponse<Boolean> cancelJoinDing(@Valid @RequestBody ContractNodeJoinDingDTO contractNodeJoinDingDTO) {
        log.info("合同节点取消关联钉钉实例，合同节点ID：{}", contractNodeJoinDingDTO.getContractNodeID());
        return contractNodesService.cancelJoinDing(contractNodeJoinDingDTO);
    }

    /**
     * 已收到足额发票
     *
     * @param contractNodeReceiveInvoiceDTO 已收到足额发票DTO
     * @return 节点状态计算结果
     */
    @SatPermission(apiDesc = "已收到足额发票")
    @Operation(summary = "已收到足额发票", description = "标记合同节点是否已收到足额发票，并返回节点状态计算结果")
    @PostMapping("/receiveInvoice")
    public CommonResponse<Boolean> receiveInvoice(@Valid @RequestBody ContractNodeReceiveInvoiceDTO contractNodeReceiveInvoiceDTO) {
        log.info("已收到足额发票，合同节点ID：{}", contractNodeReceiveInvoiceDTO.getNodeId());
        return contractNodesService.receiveInvoice(contractNodeReceiveInvoiceDTO);
    }

    /**
     * 拨款结果填写
     *
     * @param contractNodeFundsResultDTO 合同节点拨款结果DTO
     * @return 节点状态计算结果
     */
    @SatPermission(apiDesc = "拨款结果填写")
    @Operation(summary = "拨款结果填写", description = "填写合同节点的拨款结果（确认金额、收/支时间），并返回节点状态计算结果")
    @PostMapping("/fundsResult")
    public CommonResponse<Boolean> fundsResult(@Valid @RequestBody ContractNodeFundsResultDTO contractNodeFundsResultDTO) {
        log.info("拨款结果填写，合同节点ID：{}", contractNodeFundsResultDTO.getNodeId());
        return contractNodesService.fundsResult(contractNodeFundsResultDTO);
    }

    /**
     * 发起节点收款
     * <p>仅「项目收款合同」的合同节点可发起；生成一条待确认的节点收款单，节点状态此时不变。</p>
     *
     * @param initiateDTO 发起收款DTO（合同、节点、收款金额、收款日期、付款单位等）
     * @return 节点收款单ID
     */
    @SatPermission(apiDesc = "发起节点收款")
    @Operation(summary = "发起节点收款",
            description = "负责人对【项目收款合同】的合同节点发起请款登记，须上传请款凭证，生成一条待确认的节点收款单；"
                    + "同一节点支持分次发起，累计收款金额（含待确认）不得超过节点含税金额；"
                    + "所属项目已关闭时不可发起")
    @PostMapping("/receipt/initiate")
    public CommonResponse<Long> initiateNodeReceipt(@Valid @RequestBody ContractNodeReceiptInitiateDTO initiateDTO) {
        log.info("发起节点收款，合同ID：{}，节点ID：{}", initiateDTO.getContractId(), initiateDTO.getContractNodeId());
        return contractNodeReceiptService.initiateReceipt(initiateDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 待确认收款单列表
     * <p>查询某合同节点下处于待确认状态的节点收款单，供管理人员在「确认收款」弹窗中逐条确认。</p>
     *
     * @param contractNodeId 合同节点ID
     * @return 待确认收款单列表
     */
    @SatPermission(apiDesc = "待确认收款单列表")
    @Operation(summary = "待确认收款单列表",
            description = "查询指定合同节点下的待确认（PENDING_CONFIRM）节点收款单，按发起时间倒序返回；"
                    + "仅管理人员（超管 / 本模块管理员）可查询")
    @PostMapping("/receipt/pendingList")
    public CommonResponse<List<ContractNodeReceiptPendingVO>> listPendingNodeReceipts(
            @Valid @RequestBody ContractNodeReceiptPendingQueryDTO queryDTO) {
        log.info("查询待确认收款单列表，合同节点ID：{}", queryDTO.getContractNodeId());
        return CommonResponse.success(contractNodeReceiptService.listPendingReceipts(queryDTO.getContractNodeId()));
    }

    /**
     * 节点收款明细分页列表
     * <p>一行 = 一张节点收款单（含待确认与已确认），带出所属项目 / 合同 / 标的 / 节点信息；
     * 用于在收付款节点列表中查看逐笔收款实绩（含批量导入的历史到款补录）。</p>
     *
     * @param query 查询DTO（分页 + 节点/合同/项目/状态/来源/日期区间）
     * @return 收款明细分页结果
     */
    @SatPermission(apiDesc = "节点收款明细分页查询")
    @Operation(summary = "节点收款明细分页查询",
            description = "分页查询节点收款单明细，一行一张收款单（含待确认与已确认），带出项目 / 合同 / 标的 / 节点信息；"
                    + "支持按合同、节点、项目、节点名称、确认状态、来源类型与收款日期区间过滤；"
                    + "管理人员可查全部，普通用户仅可查本人负责项目的收款单")
    @PostMapping("/receipt/page")
    public CommonResponse<Page<ContractNodeReceiptPageVO>> listContractNodeReceiptPage(
            @Valid @RequestBody ContractNodeReceiptPageQueryDTO query) {
        log.info("分页查询节点收款明细");
        return CommonResponse.success(contractNodeReceiptService.listReceiptPage(query));
    }

    /**
     * 确认收款
     * <p>必须上传确认附件；确认成功后回写节点累计已收款金额、收/支时间、实际完成时间与确认人，
     * 并在确认金额足额节点含税金额时将节点状态置为完成状态（已结清），未足额则保持待收 / 待付等中间态。</p>
     *
     * @param confirmDTO 确认收款DTO（收款单ID、确认附件）
     * @return 是否确认成功
     */
    @SatPermission(apiDesc = "确认收款")
    @Operation(summary = "确认收款",
            description = "确认节点收款单：必须上传确认附件；确认成功后回写节点累计已收款金额、"
                    + "节点收/支时间、实际完成时间与确认人，并在确认金额足额节点含税金额时将节点状态置为完成状态"
                    + "（SETTLED 已结清），未足额则保持待收款等中间态；"
                    + "同一收款单不可重复确认；仅管理人员（超管 / 本模块管理员）可确认")
    @PostMapping("/receipt/confirm")
    public CommonResponse<Boolean> confirmNodeReceipt(@Valid @RequestBody ContractNodeReceiptConfirmDTO confirmDTO) {
        log.info("确认收款，收款单ID：{}", confirmDTO.getReceiptId());
        return contractNodeReceiptService.confirmReceipt(confirmDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 批量确认收款
     * <p>一次确认多条已发起的节点收款单，多条单据<b>共用同一份确认凭证</b>；
     * 确认成功后按节点回写累计已收款金额、收/支时间、实际完成时间与确认人，
     * 并在确认金额足额节点含税金额时将节点状态置为完成状态（已结清），未足额则保持待收 / 待付等中间态。</p>
     *
     * @param confirmDTO 批量确认DTO（收款单ID列表、确认附件）
     * @return 是否确认成功
     */
    @SatPermission(apiDesc = "批量确认收款")
    @Operation(summary = "批量确认收款",
            description = "批量确认节点收款单：传入多条待确认收款单ID，共享同一份确认附件；"
                    + "全部校验通过后统一置为已确认（CONFIRMED），并按涉及节点分别回写累计已收款金额、"
                    + "节点收/支时间、实际完成时间与确认人，并在确认金额足额节点含税金额时将节点状态置为完成状态"
                    + "（SETTLED 已结清），未足额则保持待收款等中间态；"
                    + "任一收款单不存在或已确认则整批不落库；仅管理人员（超管 / 本模块管理员）可确认")
    @PostMapping("/receipt/confirmBatch")
    public CommonResponse<Boolean> confirmNodeReceiptBatch(@Valid @RequestBody ContractNodeReceiptBatchConfirmDTO confirmDTO) {
        log.info("批量确认收款，收款单数量：{}", ObjectUtil.isNull(confirmDTO.getReceiptIds()) ? 0 : confirmDTO.getReceiptIds().size());
        return contractNodeReceiptService.confirmReceiptBatch(confirmDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 发起节点付款
     * <p>仅「项目付款合同」的合同节点可发起；生成一条待确认的节点付款单，节点状态此时不变。</p>
     *
     * @param initiateDTO 发起付款DTO（合同、节点、付款金额、付款日期、收款单位等）
     * @return 节点付款单ID
     */
    @SatPermission(apiDesc = "发起节点付款")
    @Operation(summary = "发起节点付款",
            description = "负责人对【项目付款合同】的合同节点发起付款登记，须上传付款凭证，生成一条待确认的节点付款单；"
                    + "同一节点支持分次发起，累计付款金额（含待确认）不得超过节点含税金额；"
                    + "所属项目已关闭时不可发起")
    @PostMapping("/payment/initiate")
    public CommonResponse<Long> initiateNodePayment(@Valid @RequestBody ContractNodePaymentInitiateDTO initiateDTO) {
        log.info("发起节点付款，合同ID：{}，节点ID：{}", initiateDTO.getContractId(), initiateDTO.getContractNodeId());
        return contractNodePaymentService.initiatePayment(initiateDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 待确认付款单列表
     * <p>查询某合同节点下处于待确认状态的节点付款单，供管理人员在「确认付款」弹窗中逐条确认。</p>
     *
     * @param queryDTO 待确认付款单查询DTO（合同节点ID）
     * @return 待确认付款单列表
     */
    @SatPermission(apiDesc = "待确认付款单列表")
    @Operation(summary = "待确认付款单列表",
            description = "查询指定合同节点下的待确认（PENDING_CONFIRM）节点付款单，按发起时间倒序返回；"
                    + "仅管理人员（超管 / 本模块管理员）可查询")
    @PostMapping("/payment/pendingList")
    public CommonResponse<List<ContractNodePaymentPendingVO>> listPendingNodePayments(
            @Valid @RequestBody ContractNodePaymentPendingQueryDTO queryDTO) {
        log.info("查询待确认付款单列表，合同节点ID：{}", queryDTO.getContractNodeId());
        return CommonResponse.success(contractNodePaymentService.listPendingPayments(queryDTO.getContractNodeId()));
    }

    /**
     * 节点付款明细分页列表
     * <p>一行 = 一张节点付款单（含待确认与已确认），带出所属项目 / 合同 / 标的 / 节点信息；
     * 用于在收付款节点列表中查看逐笔付款实绩（含批量导入的历史付款补录）。</p>
     *
     * @param query 查询DTO（分页 + 节点/合同/项目/状态/来源/日期区间）
     * @return 付款明细分页结果
     */
    @SatPermission(apiDesc = "节点付款明细分页查询")
    @Operation(summary = "节点付款明细分页查询",
            description = "分页查询节点付款单明细，一行一张付款单（含待确认与已确认），带出项目 / 合同 / 标的 / 节点信息；"
                    + "支持按合同、节点、项目、节点名称、确认状态、来源类型与付款日期区间过滤；"
                    + "管理人员可查全部，普通用户仅可查本人负责项目的付款单")
    @PostMapping("/payment/page")
    public CommonResponse<Page<ContractNodePaymentPageVO>> listContractNodePaymentPage(
            @Valid @RequestBody ContractNodePaymentPageQueryDTO query) {
        log.info("分页查询节点付款明细");
        return CommonResponse.success(contractNodePaymentService.listPaymentPage(query));
    }

    /**
     * 确认付款
     * <p>必须上传确认附件；确认成功后回写节点累计已付款金额、收/支时间、实际完成时间与确认人，
     * 并在确认金额足额节点含税金额时将节点状态置为完成状态（已结清），未足额则保持待收 / 待付等中间态。</p>
     *
     * @param confirmDTO 确认付款DTO（付款单ID、确认附件）
     * @return 是否确认成功
     */
    @SatPermission(apiDesc = "确认付款")
    @Operation(summary = "确认付款",
            description = "确认节点付款单：必须上传确认附件；确认成功后回写节点累计已付款金额、"
                    + "节点收/支时间、实际完成时间与确认人，并在确认金额足额节点含税金额时将节点状态置为完成状态"
                    + "（SETTLED 已结清），未足额则保持待付款等中间态；"
                    + "同一付款单不可重复确认；仅管理人员（超管 / 本模块管理员）可确认")
    @PostMapping("/payment/confirm")
    public CommonResponse<Boolean> confirmNodePayment(@Valid @RequestBody ContractNodePaymentConfirmDTO confirmDTO) {
        log.info("确认付款，付款单ID：{}", confirmDTO.getPaymentId());
        return contractNodePaymentService.confirmPayment(confirmDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 批量确认付款
     * <p>一次确认多条已发起的节点付款单，多条单据<b>共用同一份确认凭证</b>；
     * 确认成功后按节点回写累计已付款金额、收/支时间、实际完成时间与确认人，
     * 并在确认金额足额节点含税金额时将节点状态置为完成状态（已结清），未足额则保持待收 / 待付等中间态。</p>
     *
     * @param confirmDTO 批量确认DTO（付款单ID列表、确认附件）
     * @return 是否确认成功
     */
    @SatPermission(apiDesc = "批量确认付款")
    @Operation(summary = "批量确认付款",
            description = "批量确认节点付款单：传入多条待确认付款单ID，共享同一份确认附件；"
                    + "全部校验通过后统一置为已确认（CONFIRMED），并按涉及节点分别回写累计已付款金额、"
                    + "节点收/支时间、实际完成时间与确认人，并在确认金额足额节点含税金额时将节点状态置为完成状态"
                    + "（SETTLED 已结清），未足额则保持待付款等中间态；"
                    + "任一付款单不存在或已确认则整批不落库；仅管理人员（超管 / 本模块管理员）可确认")
    @PostMapping("/payment/confirmBatch")
    public CommonResponse<Boolean> confirmNodePaymentBatch(@Valid @RequestBody ContractNodePaymentBatchConfirmDTO confirmDTO) {
        log.info("批量确认付款，付款单数量：{}", ObjectUtil.isNull(confirmDTO.getPaymentIds()) ? 0 : confirmDTO.getPaymentIds().size());
        return contractNodePaymentService.confirmPaymentBatch(confirmDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 合同节点逾期进展填报
     * <p>仅「已逾期且未完成」的合同节点可填报，且仅该节点所属项目的项目负责人可填报；每次填报追加一条记录，历史不覆盖。</p>
     *
     * @param contractNodeOverdueProgressDTO 逾期进展填报DTO（逾期原因、当期进展、目标完成计划）
     * @return 填报记录ID
     */
    @SatPermission(apiDesc = "合同节点逾期进展填报")
    @Operation(summary = "合同节点逾期进展填报",
            description = "填写逾期原因、当期进展、目标完成计划；"
                    + "前置条件为节点计划时间早于当天且节点未完成，且当前登录人为该节点所属项目的项目负责人；每次填报追加一条历史记录")
    @PostMapping("/overdueProgress")
    public CommonResponse<Long> reportOverdueProgress(
            @Valid @RequestBody ContractNodeOverdueProgressDTO contractNodeOverdueProgressDTO) {
        log.info("合同节点逾期进展填报，节点ID：{}", contractNodeOverdueProgressDTO.getNodeId());
        return CommonResponse.success(contractNodeProgressService.reportOverdueProgress(
                contractNodeOverdueProgressDTO, SpaceFusionStpUtil.getLoginInfo()));
    }

    /**
     * 合同节点逾期进展填报历史（只读历史）
     *
     * @param contractNodeProgressQueryDTO 逾期进展历史查询DTO
     * @return 该节点的逾期进展填报记录列表，按填报时间倒序
     */
    @SatPermission(apiDesc = "合同节点逾期进展填报历史查询")
    @Operation(summary = "合同节点逾期进展填报历史查询",
            description = "按合同节点ID查询该节点的全部逾期进展填报记录，含逾期原因、当期进展、目标完成计划、填报人与填报时间，按填报时间倒序")
    @PostMapping("/overdueProgress/list")
    public CommonResponse<List<ContractNodeProgressVO>> listOverdueProgress(
            @Valid @RequestBody ContractNodeProgressQueryDTO contractNodeProgressQueryDTO) {
        log.info("查询合同节点逾期进展填报历史，节点ID：{}", contractNodeProgressQueryDTO.getNodeId());
        return CommonResponse.success(contractNodeProgressService.listByNodeId(contractNodeProgressQueryDTO.getNodeId()));
    }

    /**
     * 合同节点下拉列表（3级别）
     * 1级：BProjects（项目）
     * 2级：BContracts（合同）
     * 3级：RContractNodes（合同节点）
     *
     * 注意：必须保证每一级（项目、合同、节点）都有下一级数据，否则需移除该项。
     */
    @SatPermission(apiDesc = "合同节点下拉列表")
    @Operation(summary = "合同节点下拉列表", description = "返回项目、合同、合同节点三级联动的下拉列表数据")
    @GetMapping("/selectList")
    public CommonResponse<List<VueSelectVO>> selectList() {
        // 1. 查询所有“正常”项目
        List<BProjects> projectsList = projectsService.lambdaQuery()
                .eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();
        if (CollectionUtil.isEmpty(projectsList)) {
            return CommonResponse.success(Collections.emptyList());
        }

        // 2. 批量查询项目下所有“正常”合同标的（含合同ID，供前端回传合同主表ID）
        List<RContractsSubject> contractsSubjectList = contractsSubjectService.lambdaQuery()
                .select(RContractsSubject::getSubjectContent, RContractsSubject::getId,
                        RContractsSubject::getProjectId, RContractsSubject::getContractId)
                .eq(RContractsSubject::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();
        if (CollectionUtil.isEmpty(contractsSubjectList)) {
            return CommonResponse.success(Collections.emptyList());
        }

        // 3. 批量查询合同下所有“正常”节点
        List<RContractsSubjectNodes> nodeList = contractNodesService.lambdaQuery()
                .select(RContractsSubjectNodes::getNodeName, RContractsSubjectNodes::getPlannedDate,
                        RContractsSubjectNodes::getId, RContractsSubjectNodes::getContractSubjectId,
                        RContractsSubjectNodes::getTaxNodeAmount)
                .eq(RContractsSubjectNodes::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();

        if (CollectionUtil.isEmpty(nodeList)) {
            return CommonResponse.success(Collections.emptyList());
        }
        // 4. 减少循环次数，用map做分组
        // 合同节点按合同ID分组
        Map<Long, List<RContractsSubjectNodes>> nodesByContractId = nodeList.stream()
                .collect(Collectors.groupingBy(RContractsSubjectNodes::getContractSubjectId));

        // 合同按项目ID分组
        Map<Long, List<RContractsSubject>> contractsByProjectId = contractsSubjectList.stream()
                .collect(Collectors.groupingBy(RContractsSubject::getProjectId));

        List<VueSelectVO> vueSelectVOS = new ArrayList<>();
        for (BProjects project : projectsList) {
            List<RContractsSubject> contractListForProject = contractsByProjectId.get(project.getId());
            if (CollectionUtil.isEmpty(contractListForProject)) {
                continue;
            }
            List<VueSelectVO> contractSelectVOList = new ArrayList<>();
            for (RContractsSubject contract : contractListForProject) {
                List<RContractsSubjectNodes> nodeListForContract = nodesByContractId.get(contract.getId());
                if (CollectionUtil.isEmpty(nodeListForContract)) {
                    continue;
                }
                List<VueSelectVO> nodeSelectVOList = nodeListForContract.stream()
                        .map(node -> {
                            VueSelectVO nodeVO = new VueSelectVO();
                            nodeVO.setLabel(node.getNodeName());
                            nodeVO.setKey(LocalDateTimeUtil.formatNormal(node.getPlannedDate()));
                            nodeVO.setKey1( CalcUtil.amountFmt(node.getTaxNodeAmount()));
                            nodeVO.setValue(String.valueOf(node.getId()));
                            return nodeVO;
                        }).collect(Collectors.toList());

                // value：合同标的ID；key：合同主表ID（BContracts.id），可能为空
                VueSelectVO contractVO = new VueSelectVO();
                contractVO.setLabel(contract.getSubjectContent());
                contractVO.setValue(String.valueOf(contract.getId()));
                contractVO.setKey(Objects.toString(contract.getContractId(), null));
                contractVO.setChildren(nodeSelectVOList);
                contractSelectVOList.add(contractVO);
            }
            // 只有存在合同且合同下有节点，才添加项目
            if (CollectionUtil.isNotEmpty(contractSelectVOList)) {
                VueSelectVO projectVO = new VueSelectVO();
                projectVO.setLabel(project.getProjectName());
                projectVO.setValue(String.valueOf(project.getId()));
                projectVO.setChildren(contractSelectVOList);
                vueSelectVOS.add(projectVO);
            }
        }
        return CommonResponse.success(vueSelectVOS);
    }

}
