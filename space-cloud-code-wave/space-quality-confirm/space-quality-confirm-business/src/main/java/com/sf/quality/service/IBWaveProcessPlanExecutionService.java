package com.sf.quality.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.dto.planExecution.QueryBWaveProcessPlanExecutionPageDTO;
import com.sf.quality.model.dto.planExecution.QueryProcessPlanExecutionNodeApprovalDTO;
import com.sf.quality.model.dto.planExecution.QueryWaveProcessPlanExecutionNodeDraftDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecuteDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecutionBackToWaitingDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecutionNodeDraftAddDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecutionNodeDraftEditDTO;
import com.sf.quality.model.dto.planExecution.WaveStartPlanNodeFormExecuteDTO;
import com.sf.quality.model.dto.stat.QualityConfirmModelImplementationStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmModelStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmOnlineModelStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmToBeCheckStatDTO;
import com.sf.quality.model.entity.BWaveProcessPlanExecution;
import com.sf.quality.model.vo.BWaveProcessPlanExecutionNodeDraftVO;
import com.sf.quality.model.vo.BWaveProcessPlanExecutionPageVO;
import com.sf.quality.model.vo.ProcessPlanExecutionApprovalDetailVO;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.quality.model.vo.stat.QualityConfirmModelImplementationStatOriginDataVO;
import com.sf.quality.model.vo.stat.QualityConfirmModelStatOriginDataVO;
import com.sf.quality.model.vo.stat.QualityConfirmOnlineModelStatVO;
import com.sf.quality.model.vo.stat.QualityConfirmToBeCheckStatOriginDataVO;

import java.util.List;

/**
 * <p>
 * 流程策划执行实例表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-11-04
 */
public interface IBWaveProcessPlanExecutionService extends IService<BWaveProcessPlanExecution> {

    CommonResponse<?> planExecute(WaveProcessPlanExecuteDTO dto);

    CommonResponse<?> startPlanNodeFormExecute(WaveStartPlanNodeFormExecuteDTO dto);

    /**
     * 查询流程策划执行节点审批状态详情
     *
     * @param dto 查询条件
     * @return 审批状态详情
     */
    ProcessPlanExecutionApprovalDetailVO getProcessPlanExecutionNodeApprovalDetail(QueryProcessPlanExecutionNodeApprovalDTO dto);

    /**
     * 分页查询流程策划执行实例列表
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    IPage<BWaveProcessPlanExecutionPageVO> queryProcessPlanExecutionPage(QueryBWaveProcessPlanExecutionPageDTO dto);

    List<QualityConfirmOnlineModelStatVO> onlineModelStat(QualityConfirmOnlineModelStatDTO dto);

    List<QualityConfirmModelStatOriginDataVO> modelStat(QualityConfirmModelStatDTO dto);

    List<QualityConfirmToBeCheckStatOriginDataVO> toBeCheckStat(QualityConfirmToBeCheckStatDTO dto);

    List<QualityConfirmModelImplementationStatOriginDataVO> modelImplementationStat(QualityConfirmModelImplementationStatDTO dto);

    CommonResponse<?> backToWaiting(WaveProcessPlanExecutionBackToWaitingDTO dto);

    CommonResponse<?> addDraft(WaveProcessPlanExecutionNodeDraftAddDTO dto);

    CommonResponse<?> editDraft(WaveProcessPlanExecutionNodeDraftEditDTO dto);

    CommonResponse<BWaveProcessPlanExecutionNodeDraftVO> queryDraft(QueryWaveProcessPlanExecutionNodeDraftDTO dto);
}
