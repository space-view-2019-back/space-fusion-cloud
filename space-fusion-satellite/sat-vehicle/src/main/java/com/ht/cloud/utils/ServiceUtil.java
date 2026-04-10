package com.ht.cloud.utils;

import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.entity.BVehicle;
import com.ht.cloud.model.entity.BVehicleGpsData;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.ht.cloud.service.*;
import com.ht.cloud.service.gps.AuthCodeService;
import com.ht.cloud.service.gps.DeviceConnectionService;
import com.sf.core.service.IRedisService;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @program: sat_manager
 * @description: 用于调用Service层工具类
 * @author: JiachengLai
 * @create: 2020-09-02
 **/
@Data
@Component
public class ServiceUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;

    @Autowired
    private IDEnumerateService enumerateService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBVehicleService vehicleService;

    @Autowired
    private IBVehicleSensorDataService vehicleSensorDataService;

    @Autowired
    private AuthCodeService authCodeService;

    @Autowired
    private DeviceConnectionService deviceConnectionService;

    @Autowired
    private IBVehicleGpsDataService gpsDataService;

    /**
     * 主要用于缓存TCP列表，做卫星离境检查
     */
    private Map<String, BProviderTcp> tcpInfoMap = new HashMap<>();


    /**
     * 车辆信息缓存
     */
    private Map<String, BVehicle> vehicleDataMap = new HashMap<>();

    private Long dataReceiveDelay;

    @PostConstruct
    public void init() {
        instance = this;
        initVehicleData();
    }

    public Boolean isTest() {
        return true;
    }

    public void initVehicleData() {
        vehicleService.list().forEach(item->{
            vehicleDataMap.put(item.getCarName(),item);
            vehicleDataMap.put(item.getGpsDeviceId(),item);
            item.setLastVehicleGpsData(new BVehicleGpsData());
        });
    }

}
