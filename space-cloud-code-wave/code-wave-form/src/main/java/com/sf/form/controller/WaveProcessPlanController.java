package com.sf.form.controller;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.dto.QueryWaveProcessCenterDTO;
import com.sf.form.model.dto.process.ApplyProcessNodeDTO;
import com.sf.form.model.dto.process.RollbackProcessNodeDTO;
import com.sf.form.model.dto.process.TransferProcessNodeDTO;
import com.sf.form.model.dto.processPlan.ProcessPlanSaveDTO;
import com.sf.form.model.entity.BWaveProcess;
import com.sf.form.model.entity.BWaveProcessNode;
import com.sf.form.model.entity.DynamicFormMetadata;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import com.sf.form.model.vo.WaveProcessDetailVO;
import com.sf.form.model.vo.WaveProcessNodeDetailVo;
import com.sf.form.model.vo.WaveProcessVO;
import com.sf.form.model.vo.WaveUserInfoVo;
import com.sf.form.service.IBWaveProcessNodeService;
import com.sf.form.service.IBWaveProcessPlanService;
import com.sf.form.service.IBWaveProcessService;
import com.sf.form.service.IDynamicDataService;
import com.sf.form.service.feign.SpaceFusionBasicFeignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * Wave流程策划控制器
 * 提供流程相关的API接口
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/wave-process-plan")
@SatPermission(apiDesc = "Wave流程策划控制器")
@RequiredArgsConstructor
public class WaveProcessPlanController {

    @Autowired
    private IBWaveProcessPlanService waveProcessPlanService;

    /**
     * 保存流程策划
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "保存流程策划")
    public CommonResponse<?> saveProcessPlan(@Valid @RequestBody ProcessPlanSaveDTO saveDTO) {
        saveDTO.setLoginId(SpaceFusionStpUtil.getLoginId());
        return waveProcessPlanService.saveProcessPlan(saveDTO);
    }
}
