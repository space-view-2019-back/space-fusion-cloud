package com.sf.form.controller;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.model.dto.processPlan.ProcessPlanSaveDTO;
import com.sf.form.service.IBWaveProcessPlanVersionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Wave流程策划版本控制器
 * 提供流程相关的API接口
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/wave-process-plan-version")
@SatPermission(apiDesc = "Wave流程策划版本控制器")
@RequiredArgsConstructor
public class WaveProcessPlanVersionController {

    @Autowired
    private IBWaveProcessPlanVersionService waveProcessPlanVersionService;

    /**
     * 保存流程策划
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "保存流程策划")
    public CommonResponse<?> saveProcessPlan(@Valid @RequestBody ProcessPlanSaveDTO saveDTO) {
        saveDTO.setLoginId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanVersionService.saveProcessPlan(saveDTO);
    }
}
