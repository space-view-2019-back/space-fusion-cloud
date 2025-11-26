package com.sf.biz.service;

import com.sf.biz.model.dto.contract.ContractNodeFundsResultDTO;
import com.sf.biz.model.dto.contract.ContractNodeJoinDingDTO;
import com.sf.biz.model.dto.contract.ContractNodeReceiveInvoiceDTO;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;

import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 合同节点信息表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-17
 */
public interface IRContractsSubjectNodesService extends IService<RContractsSubjectNodes> {

    CommonResponse<Boolean> nodeJoinDing(@Valid ContractNodeJoinDingDTO contractNodeJoinDingDTO);

    CommonResponse<Boolean> receiveInvoice(@Valid ContractNodeReceiveInvoiceDTO contractNodeReceiveInvoiceDTO);

    CommonResponse<Boolean> fundsResult(@Valid ContractNodeFundsResultDTO contractNodeFundsResultDTO);

    void calculateNodeStatusInternal(RContractsSubjectNodes node, BContracts contract);

    CommonResponse<Boolean> cancelJoinDing(@Valid ContractNodeJoinDingDTO contractNodeJoinDingDTO);

    void calculateNodeStatusInternal(RContractsSubjectNodes node, ContractNatureEnum contractNature);

    Map<Long, RContractsSubjectNodes> getContractNodes(Boolean isAll, Set<Long> contractNodeIds);
}
