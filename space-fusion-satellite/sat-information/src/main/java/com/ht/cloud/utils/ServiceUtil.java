package com.ht.cloud.utils;

import com.ht.cloud.controller.MemoryController;
import com.ht.cloud.factory.provider.SatProvider;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BVehicle;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.vo.ding.DingBootVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatInstructionFeignService;
import com.ht.cloud.service.feign.SatTelemetryConsumerFeignService;
import com.ht.cloud.service.feign.SatTelemetryFeignService;
import com.ht.cloud.thread.TelemetryDataThread;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.service.IRedisService;
import com.sf.mq.service.IRocketMQService;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
@Slf4j
@Component
public class ServiceUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;


    @Autowired
    private IBVehicleService vehicleService;

    @Autowired
    private IBVehicleSensorDataService vehicleSensorDataService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private ISDingTalkLogService dingTalkLogService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBProviderFrameConfigService providerFrameConfigService;

    @Autowired
    private IBProviderTcpService providerTcpService;

    @Autowired
    private IRTelemetryPlanInstructionService telemetryPlanInstructionService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private IBSecretkeyService secretkeyService;

    /*===================MQ 服务调用==========================*/
    @Autowired
    private IRocketMQService rocketMQService;

    /*===================open feign 服务调用==========================*/

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private SatInstructionFeignService satInstructionFeignService;

    @Autowired
    private SatTelemetryConsumerFeignService satTelemetryConsumerFeignService;

    @Autowired
    private SatTelemetryFeignService satTelemetryFeignService;

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private MemoryController memoryController;

    /**
     * 缓存TCP列表，用于屏蔽、放行时直接进行调整
     */
    private Map<String, SatProvider> tcpProviderMap = new HashMap<>();

    /**
     * 供应商缓存
     */
    private Map<Long, BProvider> providerMap = new HashMap<>();

    /**
     * 卫星缓存
     */
    private Map<Long, BSatellite> satelliteMap = new HashMap<>();


    /**
     * 车辆信息缓存
     */
    private Map<String, BVehicle> vehicleDataMap = new HashMap<>();

    /**
     * 包和参数的关联，缓存值内存(用于WebSocket推送最新参数)
     */
    private Map<String, List<String>> packageParamIdMap = new HashMap<>();


    /**
     * 卫星与钉钉机器人缓存
     */
    private Map<Long, Map<DingTalkLogEnum, List<DingBootVo>>> satelliteDingTalkMap = new HashMap<>();

    /**
     * 数据接收标识 失效时间
     */
    private Long dataReceiveDelay = 5L;

    /**
     * 卫星遥测线程缓存
     */
    private Map<String, TelemetryDataThread> telemetryThreadCache = new HashMap<>();

    @PostConstruct
    public void init() {
        instance = this;
        initVehicleData();
    }

    public void initVehicleData() {
        vehicleDataMap = vehicleService.list().stream().collect(Collectors.toMap(BVehicle::getCarName, Function.identity()));
        vehicleDataMap.values().forEach(item->{
            item.setLastVehicleSensorData(new BVehicleSensorData());
        });
    }

    @Value("${spring.profiles.active}")
    private String activeProfile;

    public Boolean isTest() {
        return !"pro".equals(activeProfile);
    }

    public void initMemoryData() {
        memoryController.refreshParam(null);
        memoryController.refreshProvider();
        memoryController.refreshSatellite();
    }

    public List<DingBootVo> getDingTalkRobot(Long satelliteId, DingTalkLogEnum type) {
        try {
            return satelliteDingTalkMap.get(satelliteId).get(type);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
