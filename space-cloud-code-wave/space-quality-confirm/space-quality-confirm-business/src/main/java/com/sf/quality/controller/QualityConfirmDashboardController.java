package com.sf.quality.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.dto.stat.QualityConfirmOnlineModelStatDTO;
import com.sf.quality.model.vo.stat.QualityConfirmOnlineModelStatMainVO;
import com.sf.quality.model.vo.stat.QualityConfirmOnlineModelStatVO;
import com.sf.quality.service.IBWaveProcessPlanDefinitionService;
import com.sf.quality.service.IBWaveProcessPlanExecutionNodeService;
import com.sf.quality.service.IBWaveProcessPlanExecutionService;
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
 * 质量确认系统仪表盘
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@RestController
@RequestMapping("/qualityConfirm/dashboard")
@RequiredArgsConstructor
@SatPermission(apiDesc = "型号管理控制器")
public class QualityConfirmDashboardController {

    @Autowired
    private IBWaveProcessPlanExecutionService waveProcessPlanExecutionService;

    /**
     * 线上型号情况统计
     */
    @PostMapping("/onlineModelStat")
    @SatPermission(apiDesc = "线上型号情况统计")
    public CommonResponse<QualityConfirmOnlineModelStatMainVO> onlineModelStat(@RequestBody @Valid QualityConfirmOnlineModelStatDTO dto) {
        List<QualityConfirmOnlineModelStatVO> qualityConfirmOnlineModelStatVOList = waveProcessPlanExecutionService.onlineModelStat(dto);
        QualityConfirmOnlineModelStatMainVO qualityConfirmOnlineModelStatMainVO = new QualityConfirmOnlineModelStatMainVO();
        qualityConfirmOnlineModelStatMainVO.setVoList(qualityConfirmOnlineModelStatVOList);
        if(CollectionUtil.isNotEmpty(qualityConfirmOnlineModelStatVOList)) {
            qualityConfirmOnlineModelStatMainVO.setTotalTableCount(qualityConfirmOnlineModelStatVOList.stream().mapToLong(QualityConfirmOnlineModelStatVO::getTargetTableCount).sum());
        }
        return CommonResponse.success(qualityConfirmOnlineModelStatMainVO);
    }

}
