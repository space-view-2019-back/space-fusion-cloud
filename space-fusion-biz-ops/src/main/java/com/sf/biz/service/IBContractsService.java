package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.core.model.bo.CommonResponse;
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
    CommonResponse<Long> saveContract(ContractCreateDTO contractCreateDTO, Long currentUserId);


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
     * 单独保存合同节点（新增或更新）
     * <p>
     * 更新节点时写入变更记录（b_contract_node_change_record），
     * 变更计划时间须填写变更原因，收款节点还须上传证明材料（需求 §4.5.1.4 / F-CTR-12、R23）。
     * </p>
     *
     * @param contractNodeSaveDTO 合同节点保存DTO
     * @param currentUserId 当前用户ID
     * @return 是否保存成功
     */
    Boolean saveContractNode(ContractCreateDTO.ContractSubjectNodeDTO contractNodeSaveDTO, Long currentUserId);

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
    ContractVO.ContractSubjectNodeVO getContractNodeDetail(Long nodeId);


    /**
     * @deprecated 前端已不再使用，节点更新统一走 {@link #saveContractNode}（含变更留痕）
     */
    @Deprecated
    Boolean updateReceivableContractNode(@Valid ReceivableContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId);

    /**
     * @deprecated 前端已不再使用，节点更新统一走 {@link #saveContractNode}（含变更留痕）
     */
    @Deprecated
    Boolean updateExpenditurebleContractNode(@Valid ExpenditureContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId);

    Map<Long, String> getContracts(Boolean isAll, Set<Long> nodeIds);
}
