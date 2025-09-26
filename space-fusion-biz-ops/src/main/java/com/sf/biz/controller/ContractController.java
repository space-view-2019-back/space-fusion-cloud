package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ContractCreateDTO;
import com.sf.biz.model.dto.ContractUpdateDTO;
import com.sf.biz.model.dto.ContractNodeCreateDTO;
import com.sf.biz.model.dto.ContractNodeUpdateDTO;
import com.sf.biz.model.dto.ContractDetailQueryDTO;
import com.sf.biz.model.dto.ContractPageQueryDTO;
import com.sf.biz.model.dto.ContractDeleteDTO;
import com.sf.biz.model.dto.ContractNodeDetailQueryDTO;
import com.sf.biz.model.dto.ContractNodeDeleteDTO;
import com.sf.biz.model.dto.ContractNodeStatusQueryDTO;
import com.sf.biz.model.vo.contract.ContractPageVO;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.model.vo.contract.ContractNodeVO;
import com.sf.biz.model.vo.contract.ContractNodeStatusVO;
import com.sf.biz.service.IBContractsService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;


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
    private  IBContractsService contractsService;

    /**
     * 创建合同
     * @param contractCreateDTO 合同创建DTO
     * @return 合同ID
     */
    @SatPermission(apiDesc = "创建合同")
    @PostMapping("/create")
    public CommonResponse<Long> createContract(@Valid @RequestBody ContractCreateDTO contractCreateDTO) {
        log.info("开始创建合同，合同名称：{}", contractCreateDTO.getContractName());
        // 设置创建人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
       
        Long contractId = contractsService.createContract(contractCreateDTO, currentUserId);
        return CommonResponse.success(contractId);
    }

    /**
     * 更新合同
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
     * @param contractDetailQueryDTO 合同详情查询DTO
     * @return 合同详情
     */
    @SatPermission(apiDesc = "获取合同详情")
    @PostMapping("/detail")
    public CommonResponse<ContractVO> getContractDetail(@Valid @RequestBody ContractDetailQueryDTO contractDetailQueryDTO) {
        log.info("获取合同详情，合同ID：{}", contractDetailQueryDTO.getContractId());
        ContractVO contractVO = contractsService.getContractDetail(contractDetailQueryDTO.getContractId());
        return CommonResponse.success(contractVO);
    }

    /**
     * 分页查询合同列表
     * @param contractPageQueryDTO 合同分页查询DTO
     * @return 合同分页列表
     */
    @SatPermission(apiDesc = "分页查询合同列表")
    @PostMapping("/page")
    public CommonResponse<Page<ContractPageVO>> getContractPage(@Valid @RequestBody ContractPageQueryDTO contractPageQueryDTO) {
        log.info("分页查询合同列表，页码：{}，页大小：{}", contractPageQueryDTO.getPage(), contractPageQueryDTO.getSize());
        Page<com.sf.biz.model.entity.BContracts> pageParam = new Page<>(contractPageQueryDTO.getPage(), contractPageQueryDTO.getSize());
        Page<ContractPageVO> result = contractsService.getContractPage(pageParam, contractPageQueryDTO.getContractName(), contractPageQueryDTO.getContractNumber(), 
                contractPageQueryDTO.getCounterpartyUnit(), contractPageQueryDTO.getContractNature(), contractPageQueryDTO.getProjectName(), contractPageQueryDTO.getContractHandlerId());
        return CommonResponse.success(result);
    }

    /**
     * 删除合同
     * @param contractDeleteDTO 合同删除DTO
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除合同")
    @PostMapping("/delete")
    public CommonResponse<Boolean> deleteContract(@Valid @RequestBody ContractDeleteDTO contractDeleteDTO) {
        log.info("删除合同，合同ID：{}", contractDeleteDTO.getContractId());
        Boolean result = contractsService.deleteContract(contractDeleteDTO.getContractId());
        return CommonResponse.success(result);
    }

    /**
     * 创建合同节点
     * @param contractNodeCreateDTO 合同节点创建DTO
     * @return 节点ID
     */
    @SatPermission(apiDesc = "创建合同节点")
    @PostMapping("/node/create")
    public CommonResponse<Long> createContractNode(@Valid @RequestBody ContractNodeCreateDTO contractNodeCreateDTO) {
        log.info("开始创建合同节点，合同ID：{}，节点名称：{}", contractNodeCreateDTO.getContractId(), contractNodeCreateDTO.getNodeName());
        // 设置创建人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
       
        Long nodeId = contractsService.createContractNode(contractNodeCreateDTO, currentUserId);
        return CommonResponse.success(nodeId);
    }

    /**
     * 更新合同节点
     * @param contractNodeUpdateDTO 合同节点更新DTO
     * @return 是否更新成功
     */
    @SatPermission(apiDesc = "更新合同节点")
    @PostMapping("/node/update")
    public CommonResponse<Boolean> updateContractNode(@Valid @RequestBody ContractNodeUpdateDTO contractNodeUpdateDTO) {
        log.info("开始更新合同节点，节点ID：{}", contractNodeUpdateDTO.getId());
        // 设置更新人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
       
        Boolean result = contractsService.updateContractNode(contractNodeUpdateDTO, currentUserId);
        return CommonResponse.success(result);
    }

    /**
     * 删除合同节点
     * @param contractNodeDeleteDTO 合同节点删除DTO
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除合同节点")
    @PostMapping("/node/delete")
    public CommonResponse<Boolean> deleteContractNode(@Valid @RequestBody ContractNodeDeleteDTO contractNodeDeleteDTO) {
        log.info("删除合同节点，节点ID：{}", contractNodeDeleteDTO.getNodeId());
        Boolean result = contractsService.deleteContractNode(contractNodeDeleteDTO.getNodeId());
        return CommonResponse.success(result);
    }

    /**
     * 获取合同节点详情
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
     * 计算合同节点状态
     * @param contractNodeStatusQueryDTO 合同节点状态查询DTO
     * @return 节点状态计算结果
     */
    @SatPermission(apiDesc = "计算合同节点状态")
    @PostMapping("/node/status")
    public CommonResponse<ContractNodeStatusVO> calculateContractNodeStatus(@Valid @RequestBody ContractNodeStatusQueryDTO contractNodeStatusQueryDTO) {
        log.info("计算合同节点状态，节点ID：{}", contractNodeStatusQueryDTO.getNodeId());
        ContractNodeStatusVO nodeStatusVO = contractsService.calculateNodeStatus(contractNodeStatusQueryDTO.getNodeId());
        return CommonResponse.success(nodeStatusVO);
    }

}
