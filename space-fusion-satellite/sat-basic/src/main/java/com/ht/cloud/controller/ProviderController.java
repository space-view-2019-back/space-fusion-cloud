package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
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
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import jakarta.annotation.Resource;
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
@RestController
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
     * 获取供应商列表。
     * <p>
     * 查询并返回所有供应商的信息，并按供应商名称降序排序。
     * </p>
     *
     * @return 返回包含供应商列表的响应对象
     */
    @GetMapping("/list")
    public CommonResponse<List<BProvider>> list() {
        return CommonResponse.success(providerService.lambdaQuery().orderByDesc(BProvider::getName).list());
    }

    /**
     * 获取大屏供应商列表。
     * <p>
     * 根据菜单ID查询当前用户拥有权限的供应商列表，并返回相关的站点信息。系统会获取用户授权的卫星ID，通过这些ID查询对应的供应商信息，并结合站点数据进行整理，按站点名称排序后返回。
     * </p>
     *
     * @param menuId 菜单ID，用于获取用户权限相关的卫星ID
     * @return 返回包含供应商列表的响应对象
     */
    @GetMapping(value = "/screenList")
    public CommonResponse<List<ScreenProviderVo>> totalInfo(@RequestParam Long menuId) {
        LoginUserAuthSatellite authSatellite = SatStpUtil.authedSatelliteIds(menuId, null);
        return CommonResponse.success(providerService.getAuthProvider(authSatellite.getSatelliteIds()));
    }

    @GetMapping(value = "/stationList")
    public CommonResponse<List<ScreenProviderVo>> stationList() {
        return CommonResponse.success(providerService.getAuthProvider(new ArrayList<>()));
    }

    /**
     * 设备工作计划更动通知接口
     *
     * @param satelliteCatlogNum 卫星两行根数代号
     * @param stationId          地面站ID
     * @param startTime          设备原预定的使用开始时间
     * @param endTime            设备原预定的使用结束时间
     * @return
     */
    @RequestMapping(value = "/workPlanChange/notify", method = {RequestMethod.POST, RequestMethod.GET})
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
     * 3.2.2 设备应急使用申请响应接口
     *
     * @param applyVo 应急使用申请响应数组
     * @return
     */
    @RequestMapping(value = "/emergencyApply/notify", method = {RequestMethod.POST, RequestMethod.GET})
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

    @RequestMapping(value = "/workPlan/List", method = {RequestMethod.POST, RequestMethod.GET})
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
