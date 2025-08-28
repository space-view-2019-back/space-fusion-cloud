package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.pinyin.PinyinUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.station.QueryStationDTO;
import com.ht.cloud.model.dto.station.SaveStationDTO;
import com.ht.cloud.model.dto.station.StationReceiveDTO;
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
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/station")
@SatPermission(apiDesc = "地面站管理", satellite = false)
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
     * 获取satellite
     */
    @RequestMapping("/List")
    @SatPermission(apiDesc = "地面站列表", satellite = false)
    public CommonResponse<List<BStation>> listStationsByCondition(@RequestBody QueryStationDTO queryCondition) {

        /* 获取地面站信息 */
        List<BStation> stations = stationService.lambdaQuery()
                .eq(ObjectUtil.isNotNull(queryCondition.getProviderId()), BStation::getProviderId, queryCondition.getProviderId())
                .eq(ObjectUtil.isNotNull(queryCondition.getStatus()), BStation::getStatus, queryCondition.getStatus())
                .like(StrUtil.isNotBlank(queryCondition.getName()), BStation::getName, queryCondition.getName())
                .orderByAsc(BStation::getId).list();
        List<BStation> retStaList = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(stations)) {
            List<Long> staionIds = stations.stream().map(BStation::getId).toList();
            Set<Long> proIds = stations.stream().map(item -> item.getProviderId()).collect(Collectors.toSet());
            Map<Long, BProvider> providerMap = providerService.lambdaQuery().in(BProvider::getId, proIds).list().stream().collect(Collectors.toMap(BProvider::getId, e -> e));
            Map<Long, List<RStationDetail>> staionDetailMap = stationDetailService.lambdaQuery().in(RStationDetail::getStationId, staionIds)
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
     * 新建或修改站点
     */
    @PostMapping("/saveOrUpdateStation")
    @SatPermission(apiDesc = "添加或修改", satellite = false)
    public CommonResponse<Object> saveOrUpdateStation(@RequestBody @Valid SaveStationDTO saveStationDTO) {


        /* 若为新建站点，默认设置站点启用 */
        boolean isAdd = ObjectUtil.isNotNull(saveStationDTO.getId());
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
     * @param dataId      ID
     * @param status      状态
     * @param description 描述
     * @return
     */
    @PostMapping("/changeStatus")
    @SatPermission(apiDesc = "状态切换", satellite = false)
    public CommonResponse<Object> changeStatus(@RequestParam("dataId") Long dataId, @RequestParam("status") boolean status,
                                               @RequestParam("description") String description) {


        stationService.lambdaUpdate().set(BStation::getStatus, status)
                .set(StrUtil.isNotBlank(description), BStation::getDescription, description)
                .eq(BStation::getId, dataId)
                .update();

        stationDetailService.lambdaUpdate().set(RStationDetail::getStatus, status)
                .eq(RStationDetail::getStationId, dataId)
                .update();
        return CommonResponse.success();
    }

    /**
     * @param dataId    ID
     * @param isEnabled 状态(true/false)
     * @return
     */
    @PostMapping("/changeDetailStatus")
    @SatPermission(apiDesc = "地面站功能状态切换", satellite = false)
    public CommonResponse<Object> changeDetailStatus(@RequestParam("dataId") Long dataId, @RequestParam("isEnabled") boolean isEnabled) {
        stationDetailService.lambdaUpdate().set(RStationDetail::getStatus, isEnabled)
                .eq(RStationDetail::getStationId, dataId)
                .update();

        boolean updateParent = stationDetailService.needUpdateParent(dataId);
        if (updateParent) {
            stationService.lambdaUpdate().set(BStation::getStatus, isEnabled)
                    .eq(BStation::getId, dataId)
                    .update();
        }
        return CommonResponse.success();
    }

    /**
     * 删除站点
     */
    @SatPermission(apiDesc = "删除站点", satellite = false)
    @PostMapping("/removeStation")
    public CommonResponse<Object> removeStation(Long[] id) {
        /* 删除站点 */
        stationService.lambdaUpdate().in(BStation::getId, (Object[]) id).remove();
        /* 删除站点详情 */
        stationDetailService.lambdaUpdate().in(RStationDetail::getStationId, (Object[]) id).remove();
        satelliteStationService.lambdaUpdate().in(RSatelliteStation::getStationId, (Object[]) id).remove();
        return CommonResponse.success();
    }


    @PostMapping("/receiveInfo")
    @SatPermission(apiDesc = "站点接收详情")
    public CommonResponse<StationVO> receiveInfo(@RequestBody @Valid StationReceiveDTO receiveDTO) {
        StationVO ret = new StationVO();

        // BTelemetryPlan planInfo = telemetryPlanService.getById(receiveDTO.getTelemetryPlanId());
        // if (null != planInfo) {
        //     ret.setPlanned(planInfo.getReceiveStationId());
        //     // 最新地面站标识
        //     String statcionKey = String.format(RedisGlobalConstant.HASH_SMC_INFORMATION_RECEIVE_STATION, satelliteId);
        //
        //     String tStaKey = String.format(RedisGlobalConstant.HASH_SMC_INFORMATION_RECEIVE_STATION, receiveDTO.getTelemetryPlanId());
        //
        //     Object ingStaId = redisService.get(statcionKey);
        //     if (null != ingStaId) {
        //         ret.setReceive(stationService.getStationByCache(ingStaId.toString()).getId());
        //     }
        //     ingStaId = redisService.get(statcionKey.concat("send"));
        //     if (null != ingStaId) {
        //         ret.setSend(stationService.getStationByCache(ingStaId.toString()).getId());
        //     }
        // }
        return CommonResponse.success(ret);
    }

    @PostMapping("/change")
    @SatPermission(apiDesc = "接收站点切换")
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
     * 获取卫星站点列表。
     * <p>
     * 该方法根据传入的 `querySatelliteDTO` 参数，获取指定卫星ID的授权卫星站点列表。
     * 通过调用 `providerService.getAuthProvider` 方法查询卫星站点信息，并返回给前端。
     *
     * @param querySatelliteDTO 包含卫星ID等查询条件的DTO对象
     * @return 返回包含授权卫星站点列表的 `CommonResponse<List<ScreenProviderVo>>` 对象
     */
    @PostMapping(value = "/satelliteList")
    public CommonResponse<List<ScreenProviderVo>> satelliteList(@RequestBody @Valid QuerySatelliteDTO querySatelliteDTO) {
        // 获取授权卫星站点列表
        return CommonResponse.success(providerService.getAuthProvider(Collections.singletonList(querySatelliteDTO.getSatelliteId())));
    }

}
