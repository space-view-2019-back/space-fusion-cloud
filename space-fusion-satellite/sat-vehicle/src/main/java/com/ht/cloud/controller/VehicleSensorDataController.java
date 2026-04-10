package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.vehicle.QueryVehicleSensorDataDTO;
import com.ht.cloud.model.entity.BVehicle;
import com.ht.cloud.model.entity.BVehicleGpsData;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.ht.cloud.model.vo.vehicle.VehicleSensorGpsConfigVO;
import com.ht.cloud.model.vo.vehicle.VehicleSensorGpsDataVO;
import com.ht.cloud.service.IBVehicleGpsDataService;
import com.ht.cloud.service.IBVehicleSensorDataService;
import com.ht.cloud.service.IBVehicleService;
import com.ht.cloud.service.IDEnumerateService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 内存缓存管理接口
 */

@RestController
@SatPermission(apiDesc = "传感器数据", type = ApiTypeEnum.PUBLIC_API)
@Slf4j
@RequestMapping("/vehicleSensorData")
public class VehicleSensorDataController {

    @Autowired
    private IBVehicleSensorDataService vehicleSensorDataService;

    @Autowired
    private IBVehicleGpsDataService vehicleGpsDataService;

    @Autowired
    private IBVehicleService vehicleService;

    @Autowired
    private IDEnumerateService enumerateService;

//    /**
//     * 获取最新的车载数据
//     */
//
//    @PostMapping(value = "/lastVehicleSensorData")
//    public CommonResponse<BVehicleSensorData> lastVehicleSensorData(@RequestParam Long vehicleId) {
//        BVehicle vehicle =   vehicleService.getById(vehicleId);
//        if(ObjectUtil.isNull(vehicle)) {
//            return CommonResponse.success();
//        }
//        BVehicleSensorData vehicleSensorData = new BVehicleSensorData();
//        if(ObjectUtil.isNotNull(vehicle.getLastSensorDataId())) {
//            vehicleSensorData = vehicleSensorDataService.getById(vehicle.getLastSensorDataId());
//        }
//
//        if(ObjectUtil.isNotNull(vehicle.getLastGpsDataId())) {
//            BVehicleGpsData vehicleGpsData = vehicleGpsDataService.getById(vehicle.getLastGpsDataId());
//            if(ObjectUtil.isNotNull(vehicleGpsData)) {
//                vehicleSensorData.addGpsData(vehicleGpsData);
//            }
//        }
//        return  CommonResponse.success(vehicleSensorData);
//    }
//

    /**
     * 获取车辆列表
     */
    @SatPermission(apiDesc = "获取车辆列表", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping(value = "/vehicleList")
    public CommonResponse<List<BVehicle>> vehicleList() {
        List<BVehicle>  vehicleList =  vehicleService.trainList();
        if(CollectionUtil.isNotEmpty(vehicleList)) {
            vehicleList.forEach(vehicle -> {
                BVehicleSensorData vehicleSensorData = new BVehicleSensorData();
                if(ObjectUtil.isNotNull(vehicle.getLastSensorDataId())) {
                    vehicleSensorData = vehicleSensorDataService.getById(vehicle.getLastSensorDataId());
                }
                if(ObjectUtil.isNotNull(vehicle.getLastGpsDataId())) {
                    BVehicleGpsData vehicleGpsData = vehicleGpsDataService.getById(vehicle.getLastGpsDataId());
                    if(ObjectUtil.isNotNull(vehicleGpsData)) {
                        vehicleSensorData.addGpsData(vehicleGpsData);
                    }
                }
                vehicle.setLastVehicleSensorData(vehicleSensorData);
            });
        }
        return  CommonResponse.success(vehicleList);
    }

    /**
     * 获取车载传感器数据
     */
    @SatPermission(apiDesc = "获取车载传感器数据", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping(value = "/getVehicleGpsData")
    public CommonResponse<List<VehicleSensorGpsDataVO>> getVehicleGpsData(@RequestBody @Valid QueryVehicleSensorDataDTO dto) {
        VehicleSensorGpsConfigVO cfg = JacksonUtil.parseObject(
                enumerateService.getOneByLabel("VEHICLE_DATA_CONFIG").getValue(),
                VehicleSensorGpsConfigVO.class
        );

        List<VehicleSensorGpsDataVO> list = vehicleSensorDataService.getVehicleSensorData(dto);
        if (CollectionUtil.isEmpty(list)) {
            return CommonResponse.success(list);
        }
        if(cfg.isRemovePos()){
            Iterator<VehicleSensorGpsDataVO> firstIt = list.iterator();
            VehicleSensorGpsDataVO checkVo = null;
            while (firstIt.hasNext()) {
                VehicleSensorGpsDataVO vo = firstIt.next();
                if(ObjectUtil.isNotNull(checkVo) && vo.equals(checkVo)) {
                    firstIt.remove();
                }
                checkVo = vo;
            }
        }

        int size = list.size();
        int headerSize = Math.max(0, cfg.getHeaderSize());   // 前面保留点数（如60）
        int tailMinutes = Math.max(0, cfg.getTailMinute());  // 尾部保留分钟（如30）

        if (size <= cfg.getStartSize() || size <= headerSize) {
            return CommonResponse.success(list);
        }

        // 尾部起点：以最后一个点为基准
        LocalDateTime lastTime = list.get(size - 1).getTime(),firstTime = list.get(0).getTime();
        LocalDateTime tailStart = lastTime.minusMinutes(tailMinutes);

        // 抽稀间隔（秒）：若你只有 minute 配置，就用 minute*60
        long intervalSeconds = cfg.getMinute()* (LocalDateTimeUtil.between(firstTime,lastTime,ChronoUnit.DAYS)+1) * 60L;

        // 基准时间：用首元素时间做相对秒的起点（跨天也单调递增）
        LocalDateTime base = null;

        Long lastKeptBucket = null;

        Iterator<VehicleSensorGpsDataVO> it = list.iterator();
        int index = 0;

        while (it.hasNext()) {
            VehicleSensorGpsDataVO vo = it.next();
            LocalDateTime t = vo.getTime();

            // 1) 前 headerSize 个全保留（按已有顺序）
            if (index < headerSize) {
                index++;
                base  = t;
                continue;
            }
            // 2) 尾部 tailMinutes 全保留
            if (!t.isBefore(tailStart)) {
                index++;
                continue;
            }

            // 3) 中间段：按 intervalSeconds 分桶，每桶只保留 1 个点
            long secondsFromBase = ChronoUnit.SECONDS.between(base, t);
            long bucket = secondsFromBase / intervalSeconds;

            if (lastKeptBucket == null || bucket != lastKeptBucket) {
                lastKeptBucket = bucket; // 该桶第一个点保留
                index++;
            } else {
                it.remove();             // 同桶其它点删除
            }
        }
        return CommonResponse.success(list);
    }


    private final List<String> PARAM_KEYS = List.of("temp1", "temp2","humidity1","humidity2","pm51","pm52","accel_axis_x1","accel_axis_x2"
            ,"accel_axis_y1","accel_axis_y2","accel_axis_z1","accel_axis_z2","dehumidifier_status","ffu_status","battery_level","power_mode");

    /**
     * 获取车载传感器图表数据
     */
    @SatPermission(apiDesc = "获取车载传感器图表数据", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping(value = "/getVehicleSensorChartData")
    public CommonResponse<Map<String,List<List<Object>>>> getVehicleSensorChartData(@RequestBody @Valid QueryVehicleSensorDataDTO queryVehicleSensorDataDTO) {
        if(CollectionUtil.isEmpty(queryVehicleSensorDataDTO.getParamKeys())){
            return CommonResponse.error("查询Key必传");
        }
        queryVehicleSensorDataDTO.getParamKeys().forEach(paramKey->{
            if(!PARAM_KEYS.contains(paramKey)){
               throw  new InvalidParamException(String.format("Key异常:%s", paramKey));
            }
        });
        try{
            Map<String,List<List<Object>>> retMap = new HashMap<>();
            List<Map<String,Object>> retList =  vehicleSensorDataService.getVehicleSensorChartData(queryVehicleSensorDataDTO);
            if(CollectionUtil.isNotEmpty(retList)){
                queryVehicleSensorDataDTO.getParamKeys().forEach(paramKey->{
                    List<List<Object>> dataList = new ArrayList<>();
                    retList.forEach(item->{
                        dataList.add(List.of(item.get("report_time"),item.get(paramKey)));
                    });
                    retMap.put(paramKey,dataList);
                });
            }
            return CommonResponse.success(retMap);
        }catch (Exception e){
            return CommonResponse.error("查询Key异常");
        }
    }


    /**
     * 刷新车辆航班缓存
     */
    @SatPermission(apiDesc = "刷新车辆航班缓存", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping(value = "/refresh")
    public CommonResponse<?> refresh() {
        log.info("==刷新车辆航班缓存==");
       ServiceUtil.instance.initVehicleData();
        return CommonResponse.success();
    }

}
