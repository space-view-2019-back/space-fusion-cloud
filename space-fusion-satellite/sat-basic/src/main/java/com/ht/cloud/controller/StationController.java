package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.pinyin.PinyinUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.station.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.vo.StationVO;
import com.ht.cloud.model.vo.screen.ScreenProviderVo;
import com.ht.cloud.service.*;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 地面站管理
 */
@Tag(name = "stationController", description = "地面站管理相关的接口，包括地面站查询、保存、删除、状态管理等功能")
@Slf4j
@RestController
@RequestMapping("/station")
@SatPermission(satellite = true, apiDesc = "地面站管理")
public class StationController {
    @Autowired
    private IBStationService stationService;
    @Autowired
    private IRStationDetailService stationDetailService;

    @Autowired
    private IBProviderService providerService;

    @Autowired
    private IBProviderTcpService providerTcpService;
    @Autowired
    private IBSatelliteService satelliteService;
    @Autowired
    private IBFileHistoryService fileHistoryService;
    @Autowired
    private IBFtpConfigService ftpConfigService;
    @Autowired
    private IBTelemetryPlanService telemetryPlanService;
    @Autowired
    private IRedisService redisService;
    @Autowired
    private IRSatelliteStationService satelliteStationService;
    @Autowired
    private IRocketMQService rocketMQService;

    /**
     * 地面站列表
     */
    @Operation(summary = "地面站列表", description = "查询地面站列表")
    @PostMapping("/list")
    @SatPermission(satellite = true, apiDesc = "地面站列表")
    public CommonResponse<List<BStation>> list(@RequestBody QueryStationDTO queryCondition) {

        /* 获取地面站信息 */
        List<BStation> stations = stationService.lambdaQuery()
                .eq(ObjectUtil.isNotNull(queryCondition.getProviderId()), BStation::getProviderId, queryCondition.getProviderId())
                .eq(ObjectUtil.isNotNull(queryCondition.getStatus()), BStation::getStatus, queryCondition.getStatus())
                .like(StrUtil.isNotBlank(queryCondition.getName()), BStation::getName, queryCondition.getName())
                .orderByAsc(BStation::getId).list();
        List<BStation> retStaList = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(stations)) {
            List<Long> stationIds = stations.stream().map(BStation::getId).toList();
            Set<Long> proIds = stations.stream().map(BStation::getProviderId).collect(Collectors.toSet());
            Map<Long, BProvider> providerMap = providerService.lambdaQuery().in(BProvider::getId, proIds).list().stream().collect(Collectors.toMap(BProvider::getId, e -> e));
            Map<Long, List<RStationDetail>> staionDetailMap = stationDetailService.lambdaQuery().in(RStationDetail::getStationId, stationIds)
                    .eq(ObjectUtil.isNotNull(queryCondition.getStatus()), RStationDetail::getStatus, queryCondition.getStatus())
                    .list().stream().collect(Collectors.groupingBy(RStationDetail::getStationId));
            /* 获取地面站频段和功能信息 */
            stations.forEach(item -> {
                List<RStationDetail> details = staionDetailMap.get(item.getId());
                if (CollectionUtil.isEmpty(details)) {
                    return;
                }
                HashSet<String> frequencyChannels = new HashSet<>();
                HashSet<String> functions = new HashSet<>();
                BProvider provider = providerMap.get(item.getProviderId());
                if (ObjectUtil.isNotEmpty(provider)) {
                    item.setProviderName(provider.getName());
                }
                details.forEach(detail -> {
                    String frequencyChannel = detail.getFrequencyChannel();
                    String function = detail.getFunction();
                    frequencyChannels.addAll(Arrays.asList(frequencyChannel.split("\\|")));
                    functions.addAll(Arrays.asList(function.split("\\|")));
                });
                item.setFrequencyChannels(frequencyChannels);
                item.setFunctions(functions);
                item.setStationDetails(details);
                retStaList.add(item);
            });
        }
        return CommonResponse.success(retStaList);
    }

    /**
     * 添加或修改
     */
    @Operation(summary = "添加或修改地面站", description = "添加或修改地面站信息")
    @PostMapping("/saveOrUpdateStation")
    @SatPermission(satellite = true, apiDesc = "添加或修改")
    public CommonResponse<Object> saveOrUpdateStation(@RequestBody @Valid SaveStationDTO saveStationDTO) {
        /* 若为新建站点，默认设置站点启用 */
        boolean isAdd = ObjectUtil.isNull(saveStationDTO.getId());
        boolean validError = stationService.lambdaQuery()
                .eq(BStation::getProviderId, saveStationDTO.getProviderId())
                .eq(BStation::getBitMark, saveStationDTO.getBitMark())
                .ne(!isAdd, BStation::getId, saveStationDTO.getId()).count() > 0;
        if (validError) {
            return CommonResponse.error("站标识存在");
        }
        EntityValidateUtil.valid(saveStationDTO.getStationDetails());

        BStation station = saveStationDTO.transEty();
        if (StrUtil.isNotBlank(station.getEnName())) {
            String pin = PinyinUtil.getFirstLetter(saveStationDTO.getName(), StrUtil.EMPTY).toUpperCase();
            station.setEnName(pin);
        }
        if (isAdd) {
            station.setStatus(Boolean.TRUE);
            station.setId(IdUtil.getSnowflakeNextId());
        }
        /* 保存站点信息 */
        stationService.saveOrUpdate(station);
        redisService.hSet(RedisGlobalConstant.HASH_SMC_COMMON_STATION, station.getId().toString(), JacksonUtil.toJsonString(station));
        redisService.hSet(RedisGlobalConstant.HASH_SMC_COMMON_STATION, station.getBitMark(), JacksonUtil.toJsonString(station));
        stationDetailService.lambdaUpdate().eq(RStationDetail::getStationId, station.getId()).remove();
        stationDetailService.saveBatch(saveStationDTO.getStationDetails().stream().map(item -> item.transEty(station.getId())).toList());
        return CommonResponse.success();
    }

    /**
     * 状态切换
     */
    @Operation(summary = "状态切换", description = "切换地面站状态")
    @PostMapping("/changeStatus")
    @SatPermission(satellite = true, apiDesc = "状态切换")
    public CommonResponse<Object> changeStatus(@Valid @RequestBody StationChangeStatus stationChangeStatus) {
        stationService.lambdaUpdate().set(BStation::getStatus, stationChangeStatus.isEnabled())
                .in(BStation::getId, stationChangeStatus.getDataIds())
                .update();
        stationDetailService.lambdaUpdate().set(RStationDetail::getStatus, stationChangeStatus.isEnabled())
                .in(RStationDetail::getStationId, stationChangeStatus.getDataIds())
                .update();
        return CommonResponse.success();
    }

    /**
     * 地面站功能状态切换
     */
    @PostMapping("/changeDetailStatus")
    @SatPermission(satellite = true, apiDesc = "地面站功能状态切换")
    public CommonResponse<Object> changeDetailStatus(@Valid @RequestBody StationChangeStatus stationChangeStatus) {
        List<Long> stationIds = stationDetailService.lambdaQuery()
                .select(RStationDetail::getStationId, RStationDetail::getId)
                .in(RStationDetail::getId, stationChangeStatus.getDataIds())
                .list().stream().map(RStationDetail::getStationId).toList();
        if (CollectionUtil.isNotEmpty(stationIds)) {
            stationDetailService.lambdaUpdate().set(RStationDetail::getStatus, stationChangeStatus.isEnabled())
                    .in(RStationDetail::getId, stationChangeStatus.getDataIds())
                    .update();

            Map<Long, List<RStationDetail>> stationDetailGroup =
                    stationDetailService.lambdaQuery()
                            .select(RStationDetail::getStationId, RStationDetail::getId, RStationDetail::getStatus)
                            .in(RStationDetail::getId, stationChangeStatus.getDataIds())
                            .list().stream().collect(Collectors.groupingBy(RStationDetail::getStationId));

            List<Long> changeStationIds  = new ArrayList<>();
            if(stationChangeStatus.isEnabled()) {
                stationDetailGroup.forEach((stationId,detalList)->{
                    if(detalList.stream().anyMatch(RStationDetail::getStatus)){
                        changeStationIds.add(stationId);
                    }
                });
            }else{
                stationDetailGroup.forEach((stationId,detalList)->{
                    if(detalList.stream().collect(Collectors.groupingBy(RStationDetail::getStatus)).keySet().size() == 1){
                        changeStationIds.add(stationId);
                    }
                });
            }

            if(CollectionUtil.isNotEmpty(changeStationIds)){
                stationService.lambdaUpdate()
                        .set(BStation::getStatus, stationChangeStatus.isEnabled())
                        .in(BStation::getId, changeStationIds)
                        .update();
            }
        }
        return CommonResponse.success();
    }

    /**
     * 删除站点
     */
    @Operation(summary = "删除站点", description = "删除指定的地面站")
    @SatPermission(satellite = true, apiDesc = "删除站点")
    @PostMapping("/removeStation")
    public CommonResponse<Object> removeStation(Long[] id) {
        /* 删除站点 */
        stationService.lambdaUpdate().in(BStation::getId, (Object[]) id).remove();
        /* 删除站点详情 */
        stationDetailService.lambdaUpdate().in(RStationDetail::getStationId, (Object[]) id).remove();
        satelliteStationService.lambdaUpdate().in(RSatelliteStation::getStationId, (Object[]) id).remove();
        return CommonResponse.success();
    }


    /**
     * 站点接收详情
     */
    @Operation(summary = "站点接收详情", description = "查询站点接收详情")
    @PostMapping("/receiveInfo")
    @SatPermission(satellite = true, apiDesc = "站点接收详情")
    public CommonResponse<StationVO> receiveInfo(@RequestBody @Valid StationReceiveDTO receiveDTO) {
        StationVO ret = new StationVO();

        BTelemetryPlan planInfo = telemetryPlanService.getById(receiveDTO.getTelemetryPlanId());
        if (null != planInfo) {
            ret.setPlanned(planInfo.getReceiveStationId());
            // 最新地面站标识
            String statcionKey = String.format(RedisGlobalConstant.HASH_SMC_INFORMATION_RECEIVE_STATION, receiveDTO.getSatelliteId());
//             String tStaKey = String.format(RedisGlobalConstant.HASH_SMC_INFORMATION_RECEIVE_STATION, receiveDTO.getTelemetryPlanId());
            Object ingStaId = redisService.get(statcionKey);
            if (null != ingStaId) {
                ret.setReceive(stationService.getStationByCache(ingStaId.toString()).getId());
            }
            ingStaId = redisService.get(statcionKey.concat("send"));
            if (null != ingStaId) {
                ret.setSend(stationService.getStationByCache(ingStaId.toString()).getId());
            }
        }
        return CommonResponse.success(ret);
    }

    /**
     * 接收站点切换
     */
    @Operation(summary = "接收站点切换", description = "切换接收站点")
    @PostMapping("/change")
    @SatPermission(satellite = true, apiDesc = "接收站点切换")
    public CommonResponse<Object> change(Long telemetryPlanId, Long stationId) {
        // if (null == telemetryPlanId
        //         || null == stationId) {
        //     return CommonResponse.error("参数错误！！");
        // }
        // BTelemetryPlan planInfo = telemetryPlanService.getById(telemetryPlanId);
        // if (ObjectUtil.isEmpty(planInfo)) {
        //     return CommonResponse.error("圈次ID错误！！");
        // }
        // if (ObjectUtil.isNotEmpty(planInfo.getActualEndTime())) {
        //     return CommonResponse.error("圈次已结束，禁止切换..");
        // }
        // BStation staInfo = stationService.getById(stationId);
        // if (ObjectUtil.isEmpty(staInfo)) {
        //     return CommonResponse.error("站点ID错误！！");
        // }
        // /*查询当前圈次*/
        // String telemetryKey = String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_SATELLITE_TELEMETRY_PLAN, planInfo.getSatelliteId());
        // Object telemetryInfo = redisService.get(telemetryKey);
        // planInfo.setSendStationId(staInfo.getId());
        // telemetryPlanService.saveOrUpdate(planInfo);
        // LocalDateTime checkTime = LocalDateTime.now().minusMinutes(20);
        // // 当前圈次和过境圈次匹配
        // if (null != telemetryInfo && planInfo.getId().equals(Long.valueOf(telemetryInfo.toString()))) {
        //     // 目标地址
        //     String statcionKey = String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_SATELLITE_STATION, planInfo.getSatelliteId());
        //     redisService.set(statcionKey.concat("lock"), staInfo.getProviderId());
        //     redisService.set(statcionKey.concat("send"), staInfo.getBitMark());
        //     log.info("圈次#{},更新Redis信息为【{}】", telemetryPlanId, staInfo.getBitMark());
        //     pushStationMsg(planInfo, staInfo);
        //     return CommonResponse.success(planInfo);
        // } else {
        //     // 不配，找最近的未过境圈次
        //     List<BTelemetryPlan> planList = telemetryPlanService.lambdaQuery().eq(BTelemetryPlan::getSatelliteId, planInfo.getSatelliteId())
        //             .isNull(BTelemetryPlan::getActualStartTime)
        //             .ge(BTelemetryPlan::getScheduledStartTime, checkTime).orderByAsc(BTelemetryPlan::getScheduledStartTime).list();
        //     if (CollectionUtil.isNotEmpty(planList)) {
        //         planInfo = planList.get(0);
        //         staInfo = stationService.getById(planInfo.getSendStationId());
        //         if (ObjectUtil.isEmpty(staInfo)) {
        //             return CommonResponse.error("站点ID错误！！");
        //         }
        //         // 打算过境的ID相匹配
        //         if (planInfo.getId().equals(telemetryPlanId)) {
        //             String statcionKey = String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_SATELLITE_STATION, planInfo.getSatelliteId());
        //             redisService.set(statcionKey.concat("lock"), staInfo.getProviderId());
        //             redisService.set(statcionKey.concat("send"), staInfo.getBitMark());
        //             log.info("圈次#{},更新即将过境Redis信息为【{}】", telemetryPlanId, staInfo.getBitMark());
        //             pushStationMsg(planInfo, staInfo);
        //             return CommonResponse.success(planInfo);
        //         } else {
        //             return CommonResponse.error("与即将过境圈次不一致，切换失败");
        //         }
        //     }
        // }
        return CommonResponse.error("即将过境圈为空，切换失败");
    }

    private String STATION_PORP_MSG = "圈次：%s, 遥控站点已切站至【%s】";

    private void pushStationMsg(BTelemetryPlan planInfo, BStation staInfo) {
        // String msg = String.format(STATION_PORP_MSG, planInfo.getCode(), staInfo.getName());
        // log.info("圈次#{},切换至【{}】,并推送信息", planInfo.getId(), staInfo.getName());
        //
        // RUserMessage userMsg = new RUserMessage();
        // userMsg.setId(1L);
        // userMsg.setMsgType(MessageTypeEnum.STATION_MSG);
        // userMsg.setLabel("站点切换");
        // userMsg.setMessage(msg);
        // userMsg.setTitle(userMsg.getLabel());
        //
        // Set<Long> userIdSet = userController.getUserIdByResource("stationManage");
        // if (CollectionUtil.isNotEmpty(userIdSet)) {
        //     // 推送给发令权限相关人员
        //     WebSocketMessage msgInfo =
        //             new WebSocketMessage(WebSocketPushTypeEnum.USER, CollectionUtil.join(userIdSet, ","), JacksonUtil.toJsonString(userMsg));
        //     rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_WEBSOCKET_PUSH_MSG, msgInfo);
        // }
    }


    /**
     * 获取卫星站点列表
     */
    @Operation(summary = "获取卫星站点列表", description = "获取卫星站点列表")
    @PostMapping(value = "/selectList")
    @SatPermission(satellite = true, apiDesc = "获取卫星站点列表")
    public CommonResponse<List<ScreenProviderVo>> selectList(@RequestBody @Valid QueryStationFunctionDTO querySatelliteDTO) {
        // 获取授权卫星站点列表
        return CommonResponse.success(providerService.getAuthProvider(querySatelliteDTO));
    }

}
