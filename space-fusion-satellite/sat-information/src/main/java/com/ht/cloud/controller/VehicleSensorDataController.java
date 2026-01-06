package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.dto.vehicle.QueryVehicleSensorDataDTO;
import com.ht.cloud.model.entity.BVehicle;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.ht.cloud.model.vo.vehicle.VehicleSensorGpsDataVO;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 内存缓存管理接口
 */
@Tag(name = "vehicleSensorDataController", description = "提供车载传感数据查询")
@SatPermission(apiDesc = "提供车载传感数据查询")
@RestController
@Slf4j
@RequestMapping("/vehicleSensorData")
public class VehicleSensorDataController {

    @Autowired
    private IBVehicleSensorDataService vehicleSensorDataService;

    @Autowired
    private IBVehicleService vehicleService;


    /**
     * 获取最新的车载数据
     */
    @Operation(summary = "获取最新的车载数据", description = "获取最新的车载数据（包含所有车辆）")
    @SatPermission(apiDesc = "获取最新的车载数据")
    @PostMapping(value = "/lastVehicleSensorData")
    public CommonResponse<BVehicleSensorData> lastVehicleSensorData(@RequestParam Long vehicleId) {
        return  CommonResponse.success(
                vehicleSensorDataService.getById(vehicleService.getById(vehicleId).getLastSensorDataId()));
    }

    /**
     * 获取车辆列表
     */
    @Operation(summary = "获取车辆列表", description = "获取车辆列表）")
    @SatPermission(apiDesc = "获取车辆列表")
    @PostMapping(value = "/vehicleList")
    public CommonResponse<List<BVehicle>> vehicleList() {
        return  CommonResponse.success(vehicleService.trainList());
    }

    /**
     * 获取车载传感器数据
     */
    @Operation(summary = "获取车载传感器数据")
    @SatPermission(apiDesc = "获取车载传感器数据")
    @PostMapping(value = "/getVehicleSensorData")
    public CommonResponse<List<VehicleSensorGpsDataVO>> getVehicleSensorData(@RequestBody @Valid QueryVehicleSensorDataDTO queryVehicleSensorDataDTO) {
        return CommonResponse.success(vehicleSensorDataService.getVehicleSensorData(queryVehicleSensorDataDTO));
    }


    private List<String> PARAM_KEYS = List.of("temp1", "temp2","humidity1","humidity2","pm51","pm52","accel_axis_x1","accel_axis_x2","accel_axis_y1","accel_axis_y2","accel_axis_z1","accel_axis_z2");
    /**
     * 获取车载传感器图表数据
     */
    @Operation(summary = "获取车载传感器图表数据")
    @SatPermission(apiDesc = "获取车载传感器图表数据")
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
    @Operation(summary = "刷新车辆航班缓存", description = "刷新车辆航班缓存")
    @SatPermission(apiDesc = "刷新车辆航班缓存")
    @PostMapping(value = "/refresh")
    public CommonResponse<?> refresh() {
        log.info("==刷新车辆航班缓存==");
       ServiceUtil.instance.initVehicleData();
        return CommonResponse.success();
    }

}
