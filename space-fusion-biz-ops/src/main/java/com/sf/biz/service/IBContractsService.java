package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ContractCreateDTO;
import com.sf.biz.model.dto.ContractUpdateDTO;
import com.sf.biz.model.dto.ContractNodeCreateDTO;
import com.sf.biz.model.dto.ContractNodeUpdateDTO;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.vo.contract.ContractPageVO;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.model.vo.contract.ContractNodeVO;
import com.baomidou.mybatisplus.extension.service.IService;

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
     * @param contractName 合同名称（模糊查询）
     * @param contractNumber 合同编号（模糊查询）
     * @param counterpartyUnit 对方单位（模糊查询）
     * @param contractNature 合同性质
     * @param projectName 所属项目（模糊查询）
     * @param contractHandlerId 合同经办人ID
     * @return 合同分页列表
     */
    Page<ContractPageVO> getContractPage(Page<BContracts> page, String contractName, String contractNumber, 
                                        String counterpartyUnit, ContractNatureEnum contractNature, String projectName, Long contractHandlerId);

    /**
     * 删除合同（逻辑删除，同时删除相关节点）
     * @param contractId 合同ID
     * @return 是否删除成功
     */
    Boolean deleteContract(Long contractId);

    /**
     * 单独创建合同节点
     * @param contractNodeCreateDTO 合同节点创建DTO
     * @param currentUserId 当前用户ID
     * @return 节点ID
     */
    Long createContractNode(ContractNodeCreateDTO contractNodeCreateDTO, Long currentUserId);

    /**
     * 单独更新合同节点
     * @param contractNodeUpdateDTO 合同节点更新DTO
     * @param currentUserId 当前用户ID
     * @return 是否更新成功
     */
    Boolean updateContractNode(ContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId);

    /**
     * 单独删除合同节点
     * @param nodeId 节点ID
     * @return 是否删除成功
     */
    Boolean deleteContractNode(Long nodeId);

    /**
     * 根据节点ID获取节点详情
     * @param nodeId 节点ID
     * @return 节点详情VO
     */
    ContractNodeVO getContractNodeDetail(Long nodeId);

    /**
     * 计算节点状态
     * @param nodeId 节点ID
     * @return 节点状态计算结果
     */
    com.sf.biz.model.vo.contract.ContractNodeStatusVO calculateNodeStatus(Long nodeId);
}
