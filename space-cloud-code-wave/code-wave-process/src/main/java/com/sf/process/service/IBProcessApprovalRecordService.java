package com.sf.process.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.process.model.dto.ProcessApprovalQueryDTO;
import com.sf.process.model.dto.ProcessApprovalSubmitDTO;
import com.sf.process.model.dto.ProcessApprovalOperateDTO;
import com.sf.process.model.entity.BProcessApprovalRecord;
import com.sf.process.model.enums.ProcessApprovalStatusEnum;
import com.sf.process.model.vo.ProcessApprovalVO;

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
    Long submitApproval(ProcessApprovalSubmitDTO submitDTO);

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
    ProcessApprovalVO getApprovalDetail(Long id);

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
