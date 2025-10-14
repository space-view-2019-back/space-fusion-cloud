package com.sf.form.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.ProcessApprovalDetailQueryDTO;
import com.sf.form.model.dto.ProcessApprovalOperateDTO;
import com.sf.form.model.dto.ProcessApprovalQueryDTO;
import com.sf.form.model.dto.ProcessApprovalSubmitDTO;
import com.sf.form.model.entity.BProcessApprovalRecord;
import com.sf.form.model.enums.ProcessApprovalStatusEnum;
import com.sf.form.model.vo.ProcessApprovalVO;

/**
 * <p>
 * 业务流程主表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-10
 */
public interface IBProcessApprovalRecordService extends IService<BProcessApprovalRecord> {

    /**
     * 提交审批流程
     * 支持主表和子表数据，根据流程定义JSON启动流程
     *
     * @param submitDTO 提交参数
     * @return 审批记录ID
     */
    CommonResponse<Long> submitApproval(ProcessApprovalSubmitDTO submitDTO);

    /**
     * 处理审批操作（同意、拒绝、撤销等）
     *
     * @param operateDTO 操作参数
     * @return 操作结果
     */
    Boolean processApproval(ProcessApprovalOperateDTO operateDTO);

    /**
     * 分页查询审批记录
     *
     * @param queryDTO 查询参数
     * @return 分页结果
     */
    IPage<ProcessApprovalVO> queryApprovalPage(ProcessApprovalQueryDTO queryDTO);

    /**
     * 根据ID获取审批详情
     *
     * @param id 审批记录ID
     * @return 审批详情
     */
    ProcessApprovalVO getApprovalDetail(ProcessApprovalDetailQueryDTO queryDTO);

    /**
     * 根据流程实例ID获取审批记录
     *
     * @param processInstanceId 流程实例ID
     * @return 审批记录
     */
    BProcessApprovalRecord getByProcessInstanceId(String processInstanceId);

    /**
     * 更新审批状态（Flowable回调使用）
     *
     * @param processInstanceId 流程实例ID
     * @param status 新状态
     * @param operatorId 操作人ID
     */
    void updateStatusByProcessInstanceId(String processInstanceId, ProcessApprovalStatusEnum status, Long operatorId);

    /**
     * 更新审批记录流程信息
     * 包括当前节点、当前负责人、历史审批人等
     *
     * @param processInstanceId 流程实例ID
     * @param currentNode 当前节点名称
     * @param currentAssignee 当前负责人信息(JSON格式)
     * @param historicalAssignees 历史审批人信息(JSON格式)
     */
    void updateProcessInfo(String processInstanceId, String currentNode, String currentAssignee, String historicalAssignees);

    /**
     * 更新审批完成时间
     *
     * @param processInstanceId 流程实例ID
     * @param finishTime 完成时间
     */
    void updateFinishTime(String processInstanceId, java.time.LocalDateTime finishTime);

    /**
     * 生成审批编号
     *
     * @param busType 业务类型
     * @return 审批编号
     */
    String generateApprovalNumber(com.sf.form.model.enums.ProcessBusTypeEnum busType);

    /**
     * 撤销审批流程
     *
     * @param id 审批记录ID
     * @param reason 撤销理由
     * @return 操作结果
     */
    Boolean cancelApproval(Long id, String reason);

    /**
     * 暂停审批流程
     *
     * @param id 审批记录ID
     * @param reason 暂停理由
     * @return 操作结果
     */
    Boolean suspendApproval(Long id, String reason);

    /**
     * 恢复审批流程
     *
     * @param id 审批记录ID
     * @param reason 恢复理由
     * @return 操作结果
     */
    Boolean resumeApproval(Long id, String reason);

    /**
     * 获取我的待办任务数量
     *
     * @param userId 用户ID
     * @return 待办数量
     */
    Long getMyPendingTaskCount(Long userId);

    /**
     * 获取我的申请统计
     *
     * @param userId 用户ID
     * @return 各状态申请数量统计
     */
    java.util.Map<ProcessApprovalStatusEnum, Long> getMyApplicationStatistics(Long userId);

}
