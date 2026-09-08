package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QueryMenuSatelliteDTO;
import com.ht.cloud.model.dto.station.QueryStationFunctionDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.TaskStatusEnum;
import com.ht.cloud.model.enums.hy.HuanYuApiEnum;
import com.ht.cloud.model.vo.hy.ReqWorkPlanVO;
import com.ht.cloud.model.vo.hy.RespEmergencyApplyHeaderVO;
import com.ht.cloud.model.vo.hy.RespEmergencyApplyVO;
import com.ht.cloud.model.vo.hy.ResultWorkPlanVO;
import com.ht.cloud.model.vo.screen.ScreenProviderVo;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.SatHttpUtil;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 供应商接口
 */
@Slf4j
@Tag(name = "providerController", description = "供应商接口相关的功能，包括供应商数据查询等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "供应商接口")
@RequestMapping("/provider")
public class ProviderController {

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Resource
    private IBProviderServiceNotifyService providerServiceNotifyService;

    @Autowired
    private IBProviderService providerService;

    /**
     * 获取供应商列表
     */
    @Operation(summary = "获取供应商列表", description = "获取全部供应商列表")
    @SatPermission( apiDesc = "获取供应商列表")
    @GetMapping("/list")
    public CommonResponse<List<BProvider>> list() {
        return CommonResponse.success(providerService.lambdaQuery().orderByDesc(BProvider::getName).list());
    }

    /**
     * 获取大屏供应商列表
     */
    @Operation(summary = "获取大屏供应商列表", description = "根据授权卫星获取大屏供应商列表")
    @SatPermission( apiDesc = "获取大屏供应商列表")
    @PostMapping(value = "/screenList")
    public CommonResponse<List<ScreenProviderVo>> totalInfo(@RequestBody @Valid QueryMenuSatelliteDTO menuSatelliteDTO) {
        LoginUserAuthSatellite authSatellite = SatStpUtil.authedSatelliteIds(menuSatelliteDTO);
        return CommonResponse.success(providerService.getAuthProvider(new QueryStationFunctionDTO(authSatellite.getSatelliteIds())));
    }

    /**
     * 设备工作计划更动通知接口
     */
    @Operation(summary = "设备工作计划更动通知", description = "通知设备工作计划更动并取消相关遥测计划")
    @PostMapping(value = "/workPlanChange/notify")
    @SatPermission(satellite = true, apiDesc = "设备工作计划更动通知接口")
    public CommonResponse<Boolean> workPlanChange(@RequestParam String satelliteCatlogNum,
                                                  @RequestParam String stationId, @RequestParam String startTime, @RequestParam String endTime) {
        log.info("satelliteCatlogNum#{},stationId#{},startTime#{},endTime#{}", satelliteCatlogNum, stationId, startTime, endTime);
        BSatellite sat = satelliteService.lambdaQuery().eq(BSatellite::getStationCatalogNumber, satelliteCatlogNum).one();
        if (null == sat) {
            return CommonResponse.error("satelliteCatlogNum 不存在");
        }
        BStation station = stationService.lambdaQuery().eq(BStation::getBitMark, stationId).one();
        if (null == station) {
            return CommonResponse.error("stationId 不存在");
        }
        // 取消
        List<BTelemetryPlan> planList = telemetryPlanService.lambdaQuery().eq(BTelemetryPlan::getSatelliteId, sat.getId()).eq(BTelemetryPlan::getReceiveStationId, station.getId())
                .eq(BTelemetryPlan::getScheduledStartTime, DateUtil.toLocalDateTime(startTime))
                .eq(BTelemetryPlan::getScheduledEndTime, DateUtil.toLocalDateTime(endTime)).list();
        if (CollectionUtil.isNotEmpty(planList)) {
//            Long[] telemetryPlanId = planList.stream().map(e -> e.getId()).toArray(Long[]::new);
            for (BTelemetryPlan plan : planList) {
                plan.setStatus(TaskStatusEnum.CANCEL);
                String desc = "无可以设备，取消计划";
                plan.setDescription(
                        StringUtils.isEmpty(plan.getDescription()) ? desc : plan.getDescription().concat(desc));
            }
        }

        return CommonResponse.success();
    }

    /**
     * 设备应急使用申请响应接口
     */
    @Operation(summary = "设备应急使用申请响应", description = "响应设备应急使用申请并更新相关计划")
    @PostMapping(value = "/emergencyApply/notify")
    @SatPermission(satellite = true, apiDesc = "设备应急使用申请响应接口")
    public CommonResponse<Boolean> sendInstruction(@RequestBody RespEmergencyApplyHeaderVO applyVo) {
        log.info("ReqEmergencyApplyVO#", JacksonUtil.toJsonString(applyVo));
        List<RespEmergencyApplyVO> appList = applyVo.getResponses();
        for (RespEmergencyApplyVO appVo : appList) {
            if (null != appVo.getPlans().getTtc()) {
                BTelemetryPlan dbPlan = telemetryPlanService.lambdaQuery().eq(BTelemetryPlan::getId, Long.valueOf(appVo.getToken())).one();
                if (null != dbPlan) {
                    if (StringUtils.isNotEmpty(appVo.getDescription())) {
                        String desc = appVo.getDescription();
                        dbPlan.setDescription(StringUtils.isEmpty(dbPlan.getDescription()) ? desc : dbPlan.getDescription().concat(desc));
                    }
                    if (appVo.getStatus()) {
                        dbPlan.setPlanType(0);
                    }
                    telemetryPlanService.updateById(dbPlan);
                }
            }
        }
        return CommonResponse.success();
    }

    /**
     * 工作计划列表
     */
    @Operation(summary = "工作计划列表", description = "查询设备工作计划列表")
    @PostMapping(value = "/workPlan/List")
    @SatPermission(satellite = true, apiDesc = "工作计划列表")
    public CommonResponse<Object> workPlanList(@RequestBody ReqWorkPlanVO planVo) {
        BSatellite sat = satelliteService.lambdaQuery().eq(BSatellite::getId, planVo.getSatelliteId()).one();
        planVo.setSatelliteCatlogNum(sat.getStationCatalogNumber());
        BProviderServiceNotify service =
                providerServiceNotifyService.lambdaQuery().eq(BProviderServiceNotify::getProviderId, 3L)
                        .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.WORK_PLAN.getFunCode()).one();
        ResultWorkPlanVO result = SatHttpUtil.execute(service, planVo, ResultWorkPlanVO.class);
        return CommonResponse.success(result);
    }
}
