package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.vo.contract.ContractNodeVO;
import com.sf.biz.model.vo.contract.ContractVO;
import jakarta.validation.Valid;

import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 合同信息主表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-17
 */
public interface IBContractsService extends IService<BContracts> {

    /**
     * 创建合同及合同节点
     * @param contractCreateDTO 合同创建DTO
     * @param currentUserId 当前用户ID
     * @return 合同ID
     */
    Long createContract(ContractCreateDTO contractCreateDTO, Long currentUserId);

    /**
     * 更新合同及合同节点
     * @param contractUpdateDTO 合同更新DTO
     * @param currentUserId 当前用户ID
     * @return 是否更新成功
     */
    Boolean updateContract(ContractUpdateDTO contractUpdateDTO, Long currentUserId);

    /**
     * 根据ID获取合同详情（包含节点信息）
     * @param contractId 合同ID
     * @return 合同详情VO
     */
    ContractVO getContractDetail(Long contractId);

    /**
     * 分页查询合同列表
     * @param page 分页参数
     * @return 合同分页列表
     */
    Page<ContractVO> listPage(ContractPageQueryDTO page);

    /**
     * 删除合同（逻辑删除，同时删除相关节点）
     * @param contractId 合同ID
     * @return 是否删除成功
     */
    void deleteContract(Long contractId);


    /**
     * 单独更新合同节点
     * @param contractNodeSaveDTO 合同节点更新DTO
     * @param currentUserId 当前用户ID
     * @return 是否更新成功
     */
    Boolean saveContractNode(ContractNodeSaveDTO contractNodeSaveDTO, Long currentUserId);

    /**
     * 单独删除合同节点
     * @param nodeId 节点ID
     * @return 是否删除成功
     */
    void deleteContractNode(Long nodeId);

    /**
     * 根据节点ID获取节点详情
     * @param nodeId 节点ID
     * @return 节点详情VO
     */
    ContractNodeVO getContractNodeDetail(Long nodeId);


    Boolean updateReceivableContractNode(@Valid ReceivableContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId);

    Boolean updateExpenditurebleContractNode(@Valid ExpenditureContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId);

    Map<Long, String> getContracts(Boolean isAll, Set<Long> nodeIds);
}
