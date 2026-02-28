package com.sf.quality.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.quality.model.dto.planExecution.QueryBWaveProcessPlanExecutionPageDTO;
import com.sf.quality.model.dto.planExecution.QueryProcessPlanExecutionNodeApprovalDTO;
import com.sf.quality.model.dto.planExecution.QueryWaveProcessPlanExecutionNodeDataDTO;
import com.sf.quality.model.dto.planExecution.QueryWaveProcessPlanExecutionNodeDraftDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecuteDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecutionBackToWaitingDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecutionNodeDraftAddDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecutionNodeDraftEditDTO;
import com.sf.quality.model.dto.planExecution.WaveStartPlanNodeFormExecuteDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanNodeJoinDefaultValueQueryDTO;
import com.sf.quality.model.entity.BWaveProcessPlanNodeJoinDefaultValue;
import com.sf.quality.model.vo.BWaveProcessPlanExecutionNodeDraftVO;
import com.sf.quality.model.vo.BWaveProcessPlanExecutionPageVO;
import com.sf.quality.model.vo.ProcessPlanExecutionApprovalDetailVO;
import com.sf.quality.model.vo.WaveProcessPlanExecutionNodeDataPageVO;
import com.sf.quality.service.IBWaveProcessPlanExecutionNodeService;
import com.sf.quality.service.IBWaveProcessPlanExecutionService;
import com.sf.quality.service.IBWaveProcessPlanNodeJoinDefaultValueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 流程策划执行管理控制器
 * 提供流程策划定义和版本管理的REST API接口
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/wave-process-plan-execution")
@RequiredArgsConstructor
@SatPermission(apiDesc = "流程策划执行管理控制器")
public class WaveProcessPlanExecutionController {

    @Autowired
    private IBWaveProcessPlanExecutionService waveProcessPlanExecutionService;

    @Autowired
    private IBWaveProcessPlanExecutionNodeService waveProcessPlanExecutionNodeService;

    @Autowired
    private IBWaveProcessPlanNodeJoinDefaultValueService waveProcessPlanNodeJoinDefaultValueService;

    /**
     * 执行对应版本id的流程策划
     */
    @PostMapping("/planExecute")
    @SatPermission(apiDesc = "执行对应版本id的流程策划")
    public CommonResponse<?> planExecute(@Valid @RequestBody WaveProcessPlanExecuteDTO dto) {
        dto.setLoginId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanExecutionService.planExecute(dto);
    }


    /**
     * 获取填写发起审批列表（待办）
     */
    @PostMapping("/listPlanExecute")
    @SatPermission(apiDesc = "获取填写发起审批列表（待办）")
    public CommonResponse<Page<WaveProcessPlanExecutionNodeDataPageVO>> listPlanExecute(@RequestBody QueryWaveProcessPlanExecutionNodeDataDTO dto) {
        dto.setUserId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanExecutionNodeService.selectPageData(dto);
    }

    /**
     * 发起填写和审批
     */
    @PostMapping("/startPlanNodeFormExecute")
    @SatPermission(apiDesc = "发起填写和审批")
    public CommonResponse<?> startPlanNodeFormExecute(@Valid @RequestBody WaveStartPlanNodeFormExecuteDTO dto) {
        dto.setLoginId(SpaceFusionStpUtil.getLoginId());
        DynamicDataInsertDTO dynamicDataInsertDTO = dto.getDynamicDataInsertDTO();
        dynamicDataInsertDTO.setOperatorId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanExecutionService.startPlanNodeFormExecute(dto);
    }

    /**
     * 查询流程策划执行节点审批状态详情
     *
     * @param dto 查询条件
     * @return 审批状态详情
     */
    @PostMapping("/getProcessPlanExecutionNodeApprovalDetail")
    @SatPermission(apiDesc = "查询流程策划执行节点审批状态详情")
    public CommonResponse<ProcessPlanExecutionApprovalDetailVO> getProcessPlanExecutionNodeApprovalDetail(@Valid @RequestBody QueryProcessPlanExecutionNodeApprovalDTO dto) {
        log.info("收到查询流程策划执行节点审批状态详情请求，执行实例ID：{}", dto.getProcessPlanExecutionId());

        try {
            ProcessPlanExecutionApprovalDetailVO detail = waveProcessPlanExecutionService.getProcessPlanExecutionNodeApprovalDetail(dto);
            return CommonResponse.success(detail);
        } catch (Exception e) {
            log.error("查询流程策划执行节点审批状态详情失败", e);
            return CommonResponse.error("查询流程策划执行节点审批状态详情失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询流程策划执行实例列表
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    @PostMapping("/queryProcessPlanExecutionPage")
    @SatPermission(apiDesc = "分页查询流程策划执行实例列表")
    public CommonResponse<IPage<BWaveProcessPlanExecutionPageVO>> queryProcessPlanExecutionPage(@RequestBody QueryBWaveProcessPlanExecutionPageDTO dto) {
        log.info("收到分页查询流程策划执行实例列表请求");

        try {
            IPage<BWaveProcessPlanExecutionPageVO> page = waveProcessPlanExecutionService.queryProcessPlanExecutionPage(dto);
            return CommonResponse.success(page);
        } catch (Exception e) {
            log.error("分页查询流程策划执行实例列表失败", e);
            return CommonResponse.error("分页查询流程策划执行实例列表失败：" + e.getMessage());
        }
    }

    /**
     * 查询节点关联的默认值配置列表
     *
     * @param dto 查询条件
     * @return 默认值配置列表
     */
    @PostMapping("/queryNodeJoinDefaultValues")
    @SatPermission(apiDesc = "查询节点关联的默认值配置列表")
    public CommonResponse<List<BWaveProcessPlanNodeJoinDefaultValue>> queryNodeJoinDefaultValues(@Valid @RequestBody ProcessPlanNodeJoinDefaultValueQueryDTO dto) {
        log.info("收到查询节点关联默认值配置列表请求，节点关联ID：{}", dto.getProcessPlanNodeJoinId());

        try {
            List<BWaveProcessPlanNodeJoinDefaultValue> defaultValues = waveProcessPlanNodeJoinDefaultValueService.getByNodeJoinId(dto.getProcessPlanNodeJoinId());
            return CommonResponse.success(defaultValues);
        } catch (Exception e) {
            log.error("查询节点关联默认值配置列表失败", e);
            return CommonResponse.error("查询节点关联默认值配置列表失败：" + e.getMessage());
        }
    }

    /**
     * 回退到待办
     */
    @PostMapping("/backToWaiting")
    @SatPermission(apiDesc = "回退到待办")
    public CommonResponse<?> backToWaiting(@Valid @RequestBody WaveProcessPlanExecutionBackToWaitingDTO dto) {
        log.info("收到回退到待办请求，表单ID：{}，主表数据id：{}", dto.getFormId(), dto.getMainDataId());
        try {
            dto.setUserId(SpaceFusionStpUtil.getLoginId());
            return waveProcessPlanExecutionService.backToWaiting(dto);
        } catch (Exception e) {
            log.error("回退到待办失败", e);
            return CommonResponse.error("回退到待办失败：" + e.getMessage());
        }
    }

    /**
     * 新增草稿
     */
    @PostMapping("/addDraft")
    @SatPermission(apiDesc = "新增草稿")
    public CommonResponse<?> addDraft(@Valid @RequestBody WaveProcessPlanExecutionNodeDraftAddDTO dto) {
        dto.setUserId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanExecutionService.addDraft(dto);
    }

    /**
     * 编辑草稿
     */
    @PostMapping("/editDraft")
    @SatPermission(apiDesc = "编辑草稿")
    public CommonResponse<?> editDraft(@Valid @RequestBody WaveProcessPlanExecutionNodeDraftEditDTO dto) {
        dto.setUserId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanExecutionService.editDraft(dto);
    }

    /**
     * 查询指定草稿
     */
    @PostMapping("/queryDraft")
    @SatPermission(apiDesc = "查询指定草稿")
    public CommonResponse<BWaveProcessPlanExecutionNodeDraftVO> queryDraft(@Valid @RequestBody QueryWaveProcessPlanExecutionNodeDraftDTO dto) {
        dto.setUserId(SpaceFusionStpUtil.getLoginId());
        CommonResponse<BWaveProcessPlanExecutionNodeDraftVO> draft = waveProcessPlanExecutionService.queryDraft(dto);
        return draft;
    }

}
