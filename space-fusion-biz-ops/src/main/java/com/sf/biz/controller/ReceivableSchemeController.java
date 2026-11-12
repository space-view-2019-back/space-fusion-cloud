package com.sf.biz.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.bo.receivable.FinancialReportBO;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.receivable.SchemeCreateDTO;
import com.sf.biz.model.dto.receivable.SchemeQueryDTO;
import com.sf.biz.model.dto.receivable.SchemeUpdateDTO;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.entity.RReceivableSchemeNode;
import com.sf.biz.model.vo.receivable.FinancialReportVO;
import com.sf.biz.model.vo.receivable.SchemeQueryVO;
import com.sf.biz.service.*;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 收款计划接口
 */
@Hidden
@Slf4j
@RestController
@RequestMapping("/receivable-scheme")
@SatPermission(apiDesc = "收款计划接口")
@RequiredArgsConstructor
@Validated
public class ReceivableSchemeController {

    @Autowired
    private IBReceivableSchemeService receivableSchemeService;

    @Autowired
    private IRReceivableSchemeNodeService receivableSchemeNodeService;

    @Autowired
    private IBProjectsService projectsService;

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IRContractsSubjectNodesService contractNodesService;



    /**
     * 创建收款计划
     *
     * @param createDTO 收款计划DTO
     * @return 收款计划ID
     */
    @SatPermission(apiDesc = "创建合同")
    @PostMapping("/create")
    public CommonResponse<Long> create(@Valid @RequestBody SchemeCreateDTO createDTO) {
        log.info("创建收款计划，名称：{}", createDTO.getSchemeName());
        // 设置创建人
        Long contractId = receivableSchemeService.create(createDTO,  SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success(contractId);
    }

    /**
     * 编辑收款计划
     *
     * @param createDTO 编辑收款计划
     * @return 编辑收款计划
     */
    @SatPermission(apiDesc = "编辑收款计划")
    @PostMapping("/update")
    public CommonResponse<Long> update(@Valid @RequestBody SchemeUpdateDTO createDTO) {
        log.info("编辑收款计划，名称：{}", createDTO.getSchemeName());
        // 设置创建人
        Long contractId = receivableSchemeService.updateScheme(createDTO,  SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success(contractId);
    }

    /**
     * 删除收款计划
     * @param removeProcessDTO 删除收款计划
     */
    @SatPermission(apiDesc = "删除收款计划")
    @PostMapping("/remove")
    public CommonResponse<Long> remove(@RequestBody @Valid RemoveProcessDTO removeProcessDTO) {
        // 设置创建人
        receivableSchemeService.removeScheme(removeProcessDTO,SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }


    /**
     * 收款计划查询
     * @param queryDTO 收款计划查询
     */
    @SatPermission(apiDesc = "收款计划查询")
    @PostMapping("/listPage")
    public CommonResponse< Page<SchemeQueryVO> > listPage(@RequestBody @Valid SchemeQueryDTO queryDTO) {
        return CommonResponse.success(receivableSchemeService.listPage(queryDTO));
    }


    /**
     * 收款计划详情
     * @param dataId 数据ID
     */
    @SatPermission(apiDesc = "收款计划详情")
    @PostMapping("/detail")
    public CommonResponse<List<SchemeQueryVO.SchemeNodeVo>> detail(@RequestParam Long dataId) {
       List<RReceivableSchemeNode> rReceivableSchemeNodes =  receivableSchemeNodeService.lambdaQuery().eq(RReceivableSchemeNode::getSchemeId, dataId)
                .eq(RReceivableSchemeNode::getDelFlag, DeleteFlagEnum.NORMAL).list();
       if(CollectionUtil.isEmpty(rReceivableSchemeNodes)){
           return CommonResponse.success();
       }

        Set<Long> projectIds =  rReceivableSchemeNodes.stream().map(RReceivableSchemeNode::getProjectId).collect(Collectors.toSet());
        Set<Long> contractIds =   rReceivableSchemeNodes.stream().map(RReceivableSchemeNode::getContractId).collect(Collectors.toSet());
        Set<Long> contractNodeIds =   rReceivableSchemeNodes.stream().map(RReceivableSchemeNode::getContractNodeId).collect(Collectors.toSet());

        Map<Long, String> projects = projectsService.getProjects(Boolean.FALSE, projectIds);
        Map<Long, String> contracts = contractsService.getContracts(Boolean.FALSE, contractIds);
        Map<Long, RContractsSubjectNodes> contractNodes = contractNodesService.getContractNodes(Boolean.FALSE, contractNodeIds);
        return CommonResponse.success( rReceivableSchemeNodes.stream().map(item->SchemeQueryVO.makeNodeVo(item,contractNodes,contracts,projects)).toList());
    }



    /**
     * 收款计划报表
     * @param dataId 数据ID
     */
    @SatPermission(apiDesc = "收款计划报表")
    @PostMapping("/report")
    public CommonResponse<FinancialReportVO> report(@RequestParam Long dataId) {
        List<RReceivableSchemeNode> rReceivableSchemeNodes =  receivableSchemeNodeService.lambdaQuery().eq(RReceivableSchemeNode::getSchemeId, dataId)
                .eq(RReceivableSchemeNode::getDelFlag, DeleteFlagEnum.NORMAL).list();
        if(CollectionUtil.isEmpty(rReceivableSchemeNodes)){
            return CommonResponse.success();
        }

        FinancialReportBO financialReportBO =  FinancialReportBO.makeReport("收款计划报表");
        Set<Long> projectIds =  rReceivableSchemeNodes.stream().map(RReceivableSchemeNode::getProjectId).collect(Collectors.toSet());
        Map<Long, String> projects = projectsService.getProjects(Boolean.FALSE, projectIds);

        Set<Long> contractNodeIds =   rReceivableSchemeNodes.stream().map(RReceivableSchemeNode::getContractNodeId).collect(Collectors.toSet());
        Map<Long, RContractsSubjectNodes> contractNodes = contractNodesService.getContractNodes(Boolean.FALSE, contractNodeIds);

        rReceivableSchemeNodes.forEach(item->{
            financialReportBO.addContractNode(projects.get(item.getProjectId()), contractNodes.get(item.getContractNodeId()));
        });
        return CommonResponse.success(financialReportBO.transToVo());
    }

}
