package com.sf.quality.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.quality.model.dto.planExecution.QueryWaveProcessPlanExecutionNodeDataDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecuteDTO;
import com.sf.quality.model.dto.planExecution.WaveStartPlanNodeFormExecuteDTO;
import com.sf.quality.model.vo.WaveProcessPlanExecutionNodeDataPageVO;
import com.sf.quality.service.IBWaveProcessPlanExecutionNodeService;
import com.sf.quality.service.IBWaveProcessPlanExecutionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    /**
     * 执行对应版本id的流程策划
     */
    @RequestMapping("/planExecute")
    @SatPermission(apiDesc = "执行对应版本id的流程策划")
    public CommonResponse<?> planExecute(WaveProcessPlanExecuteDTO dto) {
        dto.setLoginId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanExecutionService.planExecute(dto);
    }


    /**
     * 获取填写发起审批列表
     */
    @RequestMapping("/listPlanExecute")
    @SatPermission(apiDesc = "获取填写发起审批列表")
    public CommonResponse<Page<WaveProcessPlanExecutionNodeDataPageVO>> listPlanExecute() {
        QueryWaveProcessPlanExecutionNodeDataDTO dto = new QueryWaveProcessPlanExecutionNodeDataDTO();
        dto.setUserId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanExecutionNodeService.selectPageData(dto);
    }

    /**
     * 发起填写和审批
     */
    @RequestMapping("/startPlanNodeFormExecute")
    @SatPermission(apiDesc = "发起填写和审批")
    public CommonResponse<?> startPlanNodeFormExecute(@Valid @RequestBody WaveStartPlanNodeFormExecuteDTO dto) {
        dto.setLoginId(SpaceFusionStpUtil.getLoginId());
        DynamicDataInsertDTO dynamicDataInsertDTO = dto.getDynamicDataInsertDTO();
        dynamicDataInsertDTO.setOperatorId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanExecutionService.startPlanNodeFormExecute(dto);
    }

    

}
