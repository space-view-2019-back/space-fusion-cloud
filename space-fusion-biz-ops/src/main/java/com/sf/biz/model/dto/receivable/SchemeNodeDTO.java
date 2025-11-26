package com.sf.biz.model.dto.receivable;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.entity.RReceivableSchemeNode;
import com.sf.core.model.enums.DeleteFlagEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 合同节点创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public  class SchemeNodeDTO {

    /**
     * 项目ID
     */
    private Long id;

    /**
     * 项目ID
     */
    @NotNull
    private Long projectId;


    /**
     * 合同ID
     */
    @NotNull
    private Long contractId;

    /**
     * 合同节点ID
     */
    @NotNull
    private Long contractNodeId;

    public RReceivableSchemeNode transEty(Long mainId, Long loginId, Map<Long, RContractsSubjectNodes> contractNodes, Map<Long, String> contracts, Map<Long, String> projects) {
        RReceivableSchemeNode node = new RReceivableSchemeNode();
        node.setProjectId(getProjectId());
        node.setContractId(getContractId());
        node.setContractNodeId(getContractNodeId());
        node.setDelFlag(DeleteFlagEnum.NORMAL);
        node.setProjectNumber(projects.get(projectId));
        node.setContractNumber(contracts.get(contractId));
        RContractsSubjectNodes rContractsSubjectNodes = contractNodes.get(contractNodeId);
        node.setNodeName(rContractsSubjectNodes.getNodeName());
        node.setNodeAmount(rContractsSubjectNodes.getTaxNodeAmount());
        node.setPlannedDate(rContractsSubjectNodes.getPlannedDate());
        node.setSchemeId(mainId);
        if (ObjectUtil.isNull(getId())) {
            node.setCreatedAt(LocalDateTime.now());
            node.setCreatedBy(loginId);
            node.setId(IdUtil.getSnowflakeNextId());
        } else {
            node.setUpdatedAt(LocalDateTime.now());
            node.setUpdatedBy(loginId);
            node.setId(getId());
        }
        node.resetVersion();
        return node;
    }

}