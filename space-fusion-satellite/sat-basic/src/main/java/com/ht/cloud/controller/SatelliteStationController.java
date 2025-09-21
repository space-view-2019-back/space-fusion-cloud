package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.RSatelliteStation;
import com.ht.cloud.model.entity.RStationDetail;
import com.ht.cloud.service.*;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("satelliteStation")
@RefreshScope
public class SatelliteStationController {
    @Autowired
    private IRSatelliteStationService satelliteStationService;
    @Autowired
    private IBSatelliteService satelliteService;
    @Autowired
    private IBStationService stationService;

    @Autowired
    private IRStationDetailService stationDetailService;
    @Autowired
    private IBProviderService providerService;
//    /**
//     * 新增或修改卫星和地面站关联
//     *
//     * @param rSatelliteStation
//     * @return
//     */
//    @SaCheckPermission(value = "satelliteManagement:display")
//    @ResponseBody
//    @RequestMapping(value = "/saveOrUpdate", method = {RequestMethod.POST})
//    public CommonResponse saveOrUpdate(@RequestBody RSatelliteStation rSatelliteStation, HttpServletRequest request) {
//        // 检查数据库中是否有对应的关联,无则新增,有则修改
//        // 如果库中无对应的satellite和stationId,则返回,如果有则新增;
//        Long userId = userController.getUserInfo(SatStpUtil.getToken(request)).getId();
//        SUser user = userService.lambdaQuery().eq(SUser::getId, userId).one();
//        Long satelliteId = rSatelliteStation.getSatelliteId();
//        Long stationId = rSatelliteStation.getStationId();
//        // 查询数据库中是否有对应的卫星和地面站,若无则返回错误信息,有则新增或修改
//        BSatellite bSatellite = satelliteService.lambdaQuery().eq(BSatellite::getId, satelliteId).one();
//        BStation station = stationService.lambdaQuery().eq(BStation::getId, stationId).one();
//        if (bSatellite == null) {
//            return CommonResponse.error("该卫星不存在");
//        } else if (station == null) {
//            return CommonResponse.error("该地面站不存在");
//        }
//        satelliteStationService.saveOrUpdate(rSatelliteStation);
//        // 记录日志
//        SServiceLog log = ServiceLogUtil.getLogInfo(ServiceLogTypeEnum.SATELLITE_SATTION_CONNECT, user.getUsername() + " 新增了卫星:" + bSatellite.getCnName() + " 和地面站:" + station.getName() + " 关联", satelliteId, satelliteId);
//        ServiceUtil.util.rocketMQTemplate.syncSend(RocketMQGlobalConstant.TOPIC_SERVICE_LOG_MSG, JacksonUtil.toJsonString(log));
//        return CommonResponse.success("卫星:" + bSatellite.getCnName() + "和地面站:" + station.getName() + "关联成功");
//    }
//
//    /**
//     * 删除地面站和卫星的关联
//     *
//     * @param satelliteStation
//     * @return
//     */
//    @SaCheckPermission(value = "satelliteManagement:display")
//    @RequestMapping(value = "/deleteSatelliteStation")
//    public CommonResponse<String> deleteSatelliteStation(String satelliteStation, HttpServletRequest request) {
//        RSatelliteStation satelliteStation1 = JacksonUtil.parseObject(satelliteStation, RSatelliteStation.class);
//        try {
//            Long userId = userController.getUserInfo(SatStpUtil.getToken(request)).getId();
//            SUser user = userService.lambdaQuery().eq(SUser::getId, userId).one();
//            Long satelliteId = satelliteStation1.getSatelliteId();
//            Long stationId = satelliteStation1.getStationId();
//            // 查询数据库中是否有对应的卫星和地面站,若无则返回错误信息,有则新增或修改
//            BSatellite bSatellite = satelliteService.lambdaQuery().eq(BSatellite::getId, satelliteId).one();
//            if (null == bSatellite) {
//                return CommonResponse.error("卫星id错误");
//            }
//            BStation station = stationService.lambdaQuery().eq(BStation::getId, stationId).one();
//            satelliteStationService.lambdaUpdate().eq(RSatelliteStation::getSatelliteId, bSatellite.getId())
//                    .eq(RSatelliteStation::getStationId, station.getId())
//                    .remove();
//            // 记录日志
//            SServiceLog log = ServiceLogUtil.getLogInfo(ServiceLogTypeEnum.SATELLITE_SATTION_DISCONNECT, user.getUsername() + "解除卫星:" + bSatellite.getCnName() + " 和地面站:" + station.getName() + " 的关联", satelliteId, satelliteId);
//            ServiceUtil.util.rocketMQTemplate.syncSend(RocketMQGlobalConstant.TOPIC_SERVICE_LOG_MSG, JacksonUtil.toJsonString(log));
//            return CommonResponse.success("卫星:" + bSatellite.getCnName() + " 和地面站:" + station.getName() + " 解除关联成功");
//        } catch (Exception e) {
//            e.printStackTrace();
//            return CommonResponse.error("卫星和地面站关联删除失败");
//        }
//    }
//
//    /**
//     * 根据卫星id查询该卫星与地面站的列表
//     * key satellite
//     *
//     * @param satelliteId
//     * @return
//     */
//    @SaCheckPermission(value = "satelliteManagement:display")
//    @RequestMapping(value = "/querySatelliteStation")
//    public CommonResponse<Map<Long, List<SatelliteStationBO>>> querySatelliteStation(Long satelliteId) {
//        List<SatelliteStationBO> list = satelliteStationService.getInfoBySatId(satelliteId);
//        Map<Long, List<SatelliteStationBO>> map = new HashMap<>();
//        map.put(satelliteId, list);
//        return CommonResponse.success(map);
//    }
//

    /**
     * 根据卫星id 和地面站任务类型显示合适的地面站
     *
     * @param satelliteId 卫星id
     * @param functions   地面站需要拥有的功能，例如：测控、数传、测控|数传
     */
    @RequestMapping("/getStationBySatelliteIdAndFunction")
    public CommonResponse<List<BStation>> getStationBySatelliteIdAndFunction(Long satelliteId, String functions) {
        /* 获取卫星有权限的地面站id */
        Set<Long> satelliteStationId = satelliteStationService
                .lambdaQuery()
                .eq(RSatelliteStation::getSatelliteId, satelliteId)
                .list()
                .stream().map(RSatelliteStation::getStationId).collect(Collectors.toSet());

        /* 获取当前已启用的地面站 */
        List<BStation> stations = stationService.lambdaQuery().eq(BStation::getStatus, true).list();
        List<Long> enabledStationIds = stations.stream().map(BStation::getId).collect(Collectors.toList());

        /* 取交集 */
        satelliteStationId.retainAll(enabledStationIds);

        /* 判断卫星是否有可用地面站 */
        if (CollectionUtil.isEmpty(satelliteStationId)) {
            return CommonResponse.error(String.format("卫星不存在可用%s地面站！", functions));
        }

        /* 获取符合任务条件的地面站频段详情 */
        List<RStationDetail> allStationDetails = new ArrayList<>();
        Arrays.asList(functions.split("\\|")).forEach(function -> {
            List<RStationDetail> stationDetails = stationDetailService.lambdaQuery().in(RStationDetail::getStationId, satelliteStationId)
                    .eq(RStationDetail::getStatus, true)
                    .like(RStationDetail::getFunction, function).list();
            stationDetails.forEach(stationDetail -> {
                stationDetail.setFunction(function);
            });
            allStationDetails.addAll(stationDetails);
        });
        /* 封装成对应的地面站目标对象 */
        List<BStation> targetStations = new ArrayList<>();
        Map<Long, BProvider> idBProviderMap = providerService.list().stream().collect(Collectors.toMap(BProvider::getId, e -> e));
        Map<Long, BStation> idBStationMap = stations.stream().collect(Collectors.toMap(BStation::getId, e -> e));
        if (CollectionUtil.isEmpty(idBStationMap)) {
            return CommonResponse.error("卫星无可用地面站");
        }
        for (RStationDetail stationDetail : allStationDetails) {
            Long stationId = stationDetail.getStationId();
            BStation tempStation = idBStationMap.get(stationId);
            if (tempStation == null) {
                continue;
            }
            BStation station = JacksonUtil.parseObject(JacksonUtil.toJsonString(tempStation), BStation.class);
            BProvider provider = idBProviderMap.get(station.getProviderId());
            station.setProvider(provider);
            station.setStationDetails(new ArrayList<>() {{
                add(stationDetail);
            }});
            station.setMaxElevation(stationDetail.getMaxElevation());
            station.setMinElevation(stationDetail.getMinElevation());
            station.setTaskType(stationDetail.getFunction());
            targetStations.add(station);
        }
        targetStations.sort(Comparator.comparing(BStation::getName, Comparator.nullsLast(String::compareTo)));
        return CommonResponse.success(targetStations);
    }

}
