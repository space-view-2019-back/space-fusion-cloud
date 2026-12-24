package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.vo.contract.ContractNodeFundPageVO;
import com.sf.biz.model.vo.contract.ContractNodePageVO;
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
     * 单独保存合同标的（新增或编辑）及其节点
     * <p>
     * 语义与 {@link #saveContract} 的标的部分一致，但只作用于单个标的，不改动合同主表、
     * 不删除其它标的（避免全量覆盖误删）。
     * <ul>
     *     <li>标的ID为空视为新增，有值视为编辑（编辑时须属于所传合同）</li>
     *     <li>节点ID为空视为新增节点，有值视为编辑节点（须属于当前标的）</li>
     *     <li>节点编辑复用 {@link #saveContractNode} 逻辑：附件必填、变更留痕、历史版本</li>
     * </ul>
     *
     * @param contractSubjectSaveDTO 合同标的新增/编辑DTO
     * @param currentUserId 当前用户ID
     * @return 合同标的ID
     */
    CommonResponse<Long> saveContractSubject(ContractSubjectSaveDTO contractSubjectSaveDTO, Long currentUserId);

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
     * 分页查询合同节点列表（含项目负责人）
     * <p>
     * 数据范围：管理人员（超管 / 本模块管理员）可查全部节点；
     * 普通用户仅可查「项目负责人是自己」的项目下的合同节点。
     * </p>
     *
     * @param page 查询条件（含分页参数）
     * @return 分页结果
     */
    Page<ContractNodePageVO> listContractNodePage(ContractNodePageQueryDTO page);

    /**
     * 分页查询已收款 / 已付款合同节点列表（节点维度）
     * <p>
     * 收款口径：节点收款单中「已确认」的单据（市场部登记 + 负责人请款确认），年份按收款日期筛选；
     * 付款口径：节点付款单中「已确认」的单据（登记即已确认 + 负责人发起付款确认），年份按付款日期筛选。
     * </p>
     * <p>
     * 数据范围：管理人员（超管 / 本模块管理员）可查全部节点；
     * 普通用户仅可查「项目负责人是自己」的项目下的合同节点。
     * </p>
     *
     * @param query 查询条件（含分页参数、合同类型、年份）
     * @return 分页结果
     */
    Page<ContractNodeFundPageVO> listContractNodeFundPage(ContractNodeFundPageQueryDTO query);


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
