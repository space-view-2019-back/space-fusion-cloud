package com.sf.biz.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.vo.contract.ContractImportRowVO;
import com.sf.biz.model.vo.contract.ContractNodeChangeRecordVO;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBContractNodeChangeRecordService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IContractImportService;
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
 * 合同相关接口
 */
@Tag(name = "contractController", description = "合同相关接口，包括合同保存、详情、分页查询、删除及合同节点相关操作")
@Slf4j
@RestController
@RequestMapping("/contract")
@SatPermission(apiDesc = "合同相关接口")
@RequiredArgsConstructor
@Validated
public class ContractController {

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
    private IContractImportService contractImportService;

    /**
     * 保存合同
     *
     * @param contractCreateDTO 合同创建DTO
     * @return 合同ID
     */
    @SatPermission(apiDesc = "保存合同")
    @Operation(summary = "保存合同", description = "保存合同及其标的、节点信息，返回合同ID")
    @PostMapping("/save")
    public CommonResponse<Long> createContract(@Valid @RequestBody ContractCreateDTO contractCreateDTO) {
        log.info("开始保存合同，合同名称：{}", contractCreateDTO.getContractName());
        // 设置创建人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
        return contractsService.saveContract(contractCreateDTO, currentUserId);
    }

    /**
     * 合同导入解析（不落库）
     *
     * @param file 合同导入模板
     * @return 逐行解析数据，字段为驼峰，前端用于填充合同草稿
     */
    @SatPermission(apiDesc = "合同导入")
    @Operation(summary = "合同导入解析",
            description = "解析合同导入模板，按行返回驼峰字段数据，前端用于填充合同草稿；不落库。"
                    + "合同标的、合同标的节点不参与导入；合同经办人返回 Excel 填写的人名")
    @PostMapping("/import")
    public CommonResponse<List<ContractImportRowVO>> importContracts(
            @Parameter(description = "合同导入模板", required = true) @RequestParam("file") MultipartFile file) {
        log.info("开始解析合同导入文件：{}", file.getOriginalFilename());
        return CommonResponse.success(contractImportService.parse(file));
    }

    /**
     * 获取合同详情
     *
     * @param contractDetailQueryDTO 合同详情查询DTO
     * @return 合同详情
     */
    @SatPermission(apiDesc = "获取合同详情")
    @Operation(summary = "获取合同详情", description = "根据合同ID查询合同详情")
    @PostMapping("/detail")
    public CommonResponse<ContractVO> getContractDetail(@Valid @RequestBody ContractDetailQueryDTO contractDetailQueryDTO) {
        log.info("获取合同详情，合同ID：{}", contractDetailQueryDTO.getContractId());
        return CommonResponse.success(contractsService.getContractDetail(contractDetailQueryDTO.getContractId()));
    }

    /**
     * 分页查询合同列表
     *
     * @param contractPageQueryDTO 合同分页查询DTO
     * @return 合同分页列表
     */
    @SatPermission(apiDesc = "分页查询合同列表")
    @Operation(summary = "分页查询合同列表", description = "按查询条件分页查询合同列表")
    @PostMapping("/page")
    public CommonResponse<Page<ContractVO>> getContractPage(@Valid @RequestBody ContractPageQueryDTO contractPageQueryDTO) {
        Page<ContractVO> result = contractsService.listPage(contractPageQueryDTO);
        return CommonResponse.success(result);
    }


    /**
     * 删除合同
     *
     * @param contractDeleteDTO 合同删除DTO
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除合同")
    @Operation(summary = "删除合同", description = "根据合同ID删除合同")
    @PostMapping("/delete")
    public CommonResponse<Boolean> deleteContract(@Valid @RequestBody ContractDeleteDTO contractDeleteDTO) {
        log.info("删除合同，合同ID：{}", contractDeleteDTO.getContractId());
        contractsService.deleteContract(contractDeleteDTO.getContractId());
        return CommonResponse.success();
    }


    /**
     * 合同节点保存
     *
     * @return 是否更新成功
     */
    @SatPermission(apiDesc = "合同节点保存")
    @Operation(summary = "合同节点保存",
            description = "新增或更新合同节点信息；更新时写入节点变更记录，变更计划时间须填写 changeReason，"
                    + "收款节点（项目收款合同）还须上传 proofFiles 证明材料")
    @PostMapping("/node/save")
    public CommonResponse<Boolean> saveContractNode(@Valid @RequestBody ContractCreateDTO.ContractSubjectNodeDTO contractNodeSaveDTO) {
        log.info("开始更新合同节点，节点ID：{}", contractNodeSaveDTO.getId());
        Boolean result = contractsService.saveContractNode(contractNodeSaveDTO, SpaceFusionStpUtil.getLoginId());
        return CommonResponse.success(result);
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
    @PostMapping("/node/changeRecord/page")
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
    @PostMapping("/node/changeRecord/list")
    public CommonResponse<List<ContractNodeChangeRecordVO>> listNodeChangeRecord(@RequestParam Long contractNodeId) {
        return CommonResponse.success(contractNodeChangeRecordService.listByNodeId(contractNodeId));
    }


    /**
     * 更新收入合同节点
     *
     * @param contractNodeUpdateDTO 更新收入合同节点
     * @return 是否更新成功
     * @deprecated 前端已不再使用，节点更新统一走 {@code /contract/node/save}（含变更留痕）
     */
    @Deprecated
    @SatPermission(apiDesc = "更新收入合同节点")
    @Operation(summary = "更新收入合同节点", description = "已废弃，节点更新统一走 /contract/node/save")
    @PostMapping("/receivableNode/update")
    public CommonResponse<Boolean> updateReceivableContractNode(@Valid @RequestBody ReceivableContractNodeUpdateDTO contractNodeUpdateDTO) {
        log.info("更新收入合同节点，节点ID：{}", contractNodeUpdateDTO.getId());
        // 设置更新人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();

        Boolean result = contractsService.updateReceivableContractNode(contractNodeUpdateDTO, currentUserId);
        return CommonResponse.success(result);
    }
    /**
     * 更新支出合同节点
     *
     * @param contractNodeUpdateDTO 更新支出合同节点
     * @return 是否更新成功
     * @deprecated 前端已不再使用，节点更新统一走 {@code /contract/node/save}（含变更留痕）
     */
    @Deprecated
    @SatPermission(apiDesc = "更新支出合同节点")
    @Operation(summary = "更新支出合同节点", description = "已废弃，节点更新统一走 /contract/node/save")
    @PostMapping("/expenditureNode/update")
    public CommonResponse<Boolean> updateExpenditureContractNode(@Valid @RequestBody ExpenditureContractNodeUpdateDTO contractNodeUpdateDTO) {
        log.info("更新支出合同节点，节点ID：{}", contractNodeUpdateDTO.getId());
        // 设置更新人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();

        Boolean result = contractsService.updateExpenditurebleContractNode(contractNodeUpdateDTO, currentUserId);
        return CommonResponse.success(result);
    }



    /**
     * 删除合同节点
     *
     * @param contractNodeDeleteDTO 合同节点删除DTO
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除合同节点")
    @Operation(summary = "删除合同节点", description = "根据节点ID删除合同节点")
    @PostMapping("/node/delete")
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
    @PostMapping("/node/detail")
    public CommonResponse<ContractVO.ContractSubjectNodeVO> getContractNodeDetail(@Valid @RequestBody ContractNodeDetailQueryDTO contractNodeDetailQueryDTO) {
        log.info("获取合同节点详情，节点ID：{}", contractNodeDetailQueryDTO.getNodeId());
        return CommonResponse.success(contractsService.getContractNodeDetail(contractNodeDetailQueryDTO.getNodeId()));
    }


    /**
     * 合同节点关联钉钉实例
     *
     * @param contractNodeJoinDingDTO 合同节点关联钉钉实例DTO
     * @return 节点状态计算结果
     */
    @SatPermission(apiDesc = "合同节点关联钉钉实例")
    @Operation(summary = "合同节点关联钉钉实例", description = "将合同节点关联到钉钉审批流程实例，并返回节点状态计算结果")
    @PostMapping("/node/joinDing")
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
    @PostMapping("/node/cancelJoinDing")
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
    @PostMapping("/node/receiveInvoice")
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
    @PostMapping("/node/fundsResult")
    public CommonResponse<Boolean> fundsResult(@Valid @RequestBody ContractNodeFundsResultDTO contractNodeFundsResultDTO) {
        log.info("拨款结果填写，合同节点ID：{}", contractNodeFundsResultDTO.getNodeId());
        return contractNodesService.fundsResult(contractNodeFundsResultDTO);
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
    @GetMapping("/node/selectList")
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
