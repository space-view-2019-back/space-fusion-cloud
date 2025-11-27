package com.sf.schedule.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.process.ApplyProcessNodeDTO;
import com.sf.form.model.dto.process.RollbackProcessNodeDTO;
import com.sf.form.model.dto.process.TransferProcessNodeDTO;
import com.sf.schedule.model.entity.BWaveProcess;
import com.sf.schedule.model.entity.BWaveProcessNode;
import jakarta.validation.Valid;

import java.util.List;

/**
 * 流程节点表 服务类
 *
 * @author system
 * @since 2025-01-15
 */
public interface IBWaveProcessNodeService extends IService<BWaveProcessNode> {

    /**
     * 根据流程ID获取所有节点
     *
     * @param processId 流程ID
     * @return 节点列表
     */
    List<BWaveProcessNode> getNodesByProcessId(Long processId);

    /**
     * 根据流程ID和序号获取节点
     *
     * @param processId 流程ID
     * @param sequence 序号
     * @return 节点信息
     */
    BWaveProcessNode getNodeByProcessIdAndSequence(Long processId, Integer sequence);

    /**
     * 更新节点审批状态
     *
     * @param nodeId 节点ID
     * @param approvalStatus 审批状态
     */
    void updateNodeApprovalStatus(Long nodeId, Integer approvalStatus);

    /**
     * 根据流程ID和序号范围获取节点列表
     *
     * @param processId 流程ID
     * @param sequence 序号
     * @return 节点列表
     */
    List<BWaveProcessNode> getNodesByProcessIdAndSequence(Long processId, Integer sequence);

    CommonResponse<String> applyNode(@Valid ApplyProcessNodeDTO applyProcessNodeDTO);

    void sendNewMessage(BWaveProcess process, List<Long> userIdList);

    void sendCardMessage(Long processId, Long userId);

    void sendCardMessageJustUpdate(BWaveProcess process, Long userId);

    CommonResponse<String> transferNode(TransferProcessNodeDTO transferProcessNodeDTO);

    CommonResponse<String> rollbackNode(RollbackProcessNodeDTO rollbackProcessNodeDTO);
}
