package com.sf.biz.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RContractNodes;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.model.vo.contract.ContractNodeVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IRContractNodesService;
import com.sf.biz.util.CalcUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;


/**
 * 合同相关接口
 */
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
    private IRContractNodesService contractNodesService;

    /**
     * 创建合同
     *
     * @param contractCreateDTO 合同创建DTO
     * @return 合同ID
     */
    @SatPermission(apiDesc = "创建合同")
    @PostMapping("/create")
    public CommonResponse<Long> createContract(@Valid @RequestBody ContractCreateDTO contractCreateDTO) {
        log.info("开始创建合同，合同名称：{}", contractCreateDTO.getContractName());
        // 设置创建人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
        if (contractCreateDTO.isSystemNode()) {
            for (ContractCreateDTO.ContractNodeCreateDTO contractNode : contractCreateDTO.getContractNodes()) {
                if (ObjectUtil.isNull(contractNode.getNodeId())) {
                    return CommonResponse.error("使用系统节点，nodeId必填");
                }
            }
        }
        Long contractId = contractsService.createContract(contractCreateDTO, currentUserId);
        return CommonResponse.success(contractId);
    }

    /**
     * 更新合同
     *
     * @param contractUpdateDTO 合同更新DTO
     * @return 是否更新成功
     */
    @SatPermission(apiDesc = "更新合同")
    @PostMapping("/update")
    public CommonResponse<Boolean> updateContract(@Valid @RequestBody ContractUpdateDTO contractUpdateDTO) {
        log.info("开始更新合同，合同ID：{}", contractUpdateDTO.getId());
        // 设置更新人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();

        Boolean result = contractsService.updateContract(contractUpdateDTO, currentUserId);
        return CommonResponse.success(result);
    }

    /**
     * 获取合同详情
     *
     * @param contractDetailQueryDTO 合同详情查询DTO
     * @return 合同详情
     */
    @SatPermission(apiDesc = "获取合同详情")
    @PostMapping("/detail")
    public CommonResponse<ContractVO> getContractDetail(@Valid @RequestBody ContractDetailQueryDTO contractDetailQueryDTO) {
        log.info("获取合同详情，合同ID：{}", contractDetailQueryDTO.getContractId());
        ContractVO contractVO = contractsService.getContractDetail(contractDetailQueryDTO.getContractId());
        calcContractNodes(contractVO);
        return CommonResponse.success(contractVO);
    }

    /**
     * 分页查询合同列表
     *
     * @param contractPageQueryDTO 合同分页查询DTO
     * @return 合同分页列表
     */
    @SatPermission(apiDesc = "分页查询合同列表")
    @PostMapping("/page")
    public CommonResponse<Page<ContractVO>> getContractPage(@Valid @RequestBody ContractPageQueryDTO contractPageQueryDTO) {
        Page<ContractVO> result = contractsService.listPage(contractPageQueryDTO);
        if(CollectionUtil.isNotEmpty(result.getRecords())){
            for (ContractVO record : result.getRecords()) {
                calcContractNodes(record);
            }
        }
        return CommonResponse.success(result);
    }
    public void calcContractNodes(ContractVO record){
        AtomicReference<BigDecimal> accumulatedAmount = new AtomicReference<>(BigDecimal.ZERO);
        record.setAccumulatedAmount(BigDecimal.ZERO);
        AtomicInteger completeCount = new AtomicInteger();
        record.setTotalAmountExcludingTax(calculateExcludingTax(record.getTotalAmountIncludingTax(),record.getTaxRate()));
        if(CollectionUtil.isNotEmpty(record.getContractNodes())){
            record.setTotalAmountIncludingTax(CalcUtil.saveScale6(record.getContractNodes().stream().map(ContractNodeVO::getNodeAmountIncludingTax).toList()));
            record.getContractNodes().forEach(item->{
                accumulatedAmount.set(accumulatedAmount.get().add(item.getNodeAmountIncludingTax()));
                if(ContractNodeStatusEnum.SETTLED.equals(item.getNodeStatus())){
                    completeCount.incrementAndGet();
                }
            });
            record.setAccumulatedRatio(CalcUtil.saveScale0(new BigDecimal((completeCount.get()/record.getContractNodes().size())*100)));
        }
        record.setAccumulatedAmount(accumulatedAmount.get());

    }

    /**
     * 删除合同
     *
     * @param contractDeleteDTO 合同删除DTO
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除合同")
    @PostMapping("/delete")
    public CommonResponse<Boolean> deleteContract(@Valid @RequestBody ContractDeleteDTO contractDeleteDTO) {
        log.info("删除合同，合同ID：{}", contractDeleteDTO.getContractId());
        contractsService.deleteContract(contractDeleteDTO.getContractId());
        return CommonResponse.success();
    }


    /**
     * 合同节点保存
     *
     * @param contractNodeSaveDTO 合同节点更新DTO
     * @return 是否更新成功
     */
    @SatPermission(apiDesc = "合同节点保存")
    @PostMapping("/node/save")
    public CommonResponse<Boolean> saveContractNode(@Valid @RequestBody ContractNodeSaveDTO contractNodeSaveDTO) {
        log.info("开始更新合同节点，节点ID：{}", contractNodeSaveDTO.getId());
        Boolean result = contractsService.saveContractNode(contractNodeSaveDTO, SpaceFusionStpUtil.getLoginId());
        return CommonResponse.success(result);
    }


    /**
     * 更新收入合同节点
     *
     * @param contractNodeUpdateDTO 更新收入合同节点
     * @return 是否更新成功
     */
    @SatPermission(apiDesc = "更新收入合同节点")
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
     */
    @SatPermission(apiDesc = "更新收入合同节点")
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
    @PostMapping("/node/detail")
    public CommonResponse<ContractNodeVO> getContractNodeDetail(@Valid @RequestBody ContractNodeDetailQueryDTO contractNodeDetailQueryDTO) {
        log.info("获取合同节点详情，节点ID：{}", contractNodeDetailQueryDTO.getNodeId());
        ContractNodeVO contractNodeVO = contractsService.getContractNodeDetail(contractNodeDetailQueryDTO.getNodeId());
        return CommonResponse.success(contractNodeVO);
    }


    /**
     * 合同节点关联钉钉实例
     *
     * @param contractNodeJoinDingDTO 合同节点关联钉钉实例DTO
     * @return 节点状态计算结果
     */
    @SatPermission(apiDesc = "合同节点关联钉钉实例")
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
    @GetMapping("/node/selectList")
    public CommonResponse<List<VueSelectVO>> selectList() {
        // 1. 查询所有“正常”项目
        List<BProjects> projectsList = projectsService.lambdaQuery()
                .eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();

        if (CollectionUtil.isEmpty(projectsList)) {
            return CommonResponse.success(Collections.emptyList());
        }

        // 2. 批量查询项目下所有“正常”合同
        List<BContracts> contractsList = contractsService.lambdaQuery()
                .eq(BContracts::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();
        if (CollectionUtil.isEmpty(contractsList)) {
            return CommonResponse.success(Collections.emptyList());
        }

        // 3. 批量查询合同下所有“正常”节点
        List<RContractNodes> nodeList = contractNodesService.lambdaQuery()
                .eq(RContractNodes::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();

        if (CollectionUtil.isEmpty(nodeList)) {
            return CommonResponse.success(Collections.emptyList());
        }
        // 4. 减少循环次数，用map做分组
        // 合同节点按合同ID分组
        Map<Long, List<RContractNodes>> nodesByContractId = nodeList.stream()
                .collect(Collectors.groupingBy(RContractNodes::getContractId));

        // 合同按项目ID分组
        Map<Long, List<BContracts>> contractsByProjectId = contractsList.stream()
                .collect(Collectors.groupingBy(BContracts::getProjectId));

        List<VueSelectVO> vueSelectVOS = new ArrayList<>();
        for (BProjects project : projectsList) {
            List<BContracts> contractListForProject = contractsByProjectId.get(project.getId());
            if (CollectionUtil.isEmpty(contractListForProject)) {
                continue;
            }
            List<VueSelectVO> contractSelectVOList = new ArrayList<>();
            for (BContracts contract : contractListForProject) {
                List<RContractNodes> nodeListForContract = nodesByContractId.get(contract.getId());
                if (CollectionUtil.isEmpty(nodeListForContract)) {
                    continue;
                }
                List<VueSelectVO> nodeSelectVOList = nodeListForContract.stream()
                        .map(node -> {
                            VueSelectVO nodeVO = new VueSelectVO();
                            nodeVO.setLabel(node.getNodeName());
                            nodeVO.setKey(LocalDateTimeUtil.formatNormal(node.getPlannedDate()));
                            nodeVO.setKey1( CalcUtil.amountFmt(node.getNodeAmountIncludingTax()));
                            nodeVO.setValue(String.valueOf(node.getId()));
                            return nodeVO;
                        }).collect(Collectors.toList());

                VueSelectVO contractVO = new VueSelectVO();
                contractVO.setLabel(contract.getContractName());
                contractVO.setValue(String.valueOf(contract.getId()));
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


    /**
     * 计算未税金额
     * @param includingTax 含税金额
     * @param taxRate 税率
     * @return 未税金额
     */
    private BigDecimal calculateExcludingTax(BigDecimal includingTax, BigDecimal taxRate) {
        if (includingTax == null || taxRate == null) {
            return BigDecimal.ZERO;
        }
        // 未税金额 = 含税金额 / (1 + 税率)
        BigDecimal divisor = BigDecimal.ONE.add(taxRate.divide(CalcUtil.BIG_DEC_100));
        return CalcUtil.saveScale6(divisor);
    }
}
