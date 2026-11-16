package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.contract.ContractCreateDTO;
import com.sf.biz.model.dto.contract.ContractNodeChangeRecordPageQueryDTO;
import com.sf.biz.model.entity.BContractNodeChangeRecord;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.vo.contract.ContractNodeChangeRecordVO;

import java.util.List;

/**
 * <p>
 * 合同节点变更记录 服务类（只读留痕，需求 §4.5.1.4 / F-CTR-12）
 * </p>
 *
 * @since 2026-11-13
 */
public interface IBContractNodeChangeRecordService extends IService<BContractNodeChangeRecord> {

    /**
     * 记录合同节点变更（新增节点不记录）
     * <p>
     * 内部按「变更前节点 + 本次提交值」计算差异，并在收款节点变更计划时间时校验证明材料必填。
     * </p>
     *
     * @param beforeNode 变更前节点（数据库中现存的节点）
     * @param saveDTO    本次提交的节点信息
     * @param contract   所属合同
     * @param currentUserId 变更人ID
     * @return 是否产生了变更（无差异时返回 false，且不写入记录）
     */
    boolean recordNodeChange(RContractsSubjectNodes beforeNode,
                             ContractCreateDTO.ContractSubjectNodeDTO saveDTO,
                             BContracts contract,
                             Long currentUserId);

    /**
     * 分页查询节点变更记录
     *
     * @param page 分页参数
     * @return 变更记录分页结果
     */
    Page<ContractNodeChangeRecordVO> listPage(ContractNodeChangeRecordPageQueryDTO page);

    /**
     * 查询指定节点的全部变更记录（前端节点行「变更记录」使用）
     *
     * @param contractNodeId 合同节点ID
     * @return 变更记录列表，按变更时间倒序
     */
    List<ContractNodeChangeRecordVO> listByNodeId(Long contractNodeId);
}
