package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.hy.HuanYuApiEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatTelemetryStatisticsFeignService;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.service.IRedisService;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * @program: sat_manager
 * @description: 用于调用Service层工具类
 * @author: JiachengLai
 * @create: 2020-09-02
 **/
@Slf4j
@Getter
@Component
public class ServiceUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;
    private final Map<Long, Map<Integer, String>> paramDescMap = new HashMap<>();
    @Autowired
    public IBSatelliteService satelliteService;
    @Autowired
    public IRedisService redisService;
    @Autowired
    public IBParamService paramService;
    @Autowired
    public IRocketMQService rocketMQService;
    @Autowired
    public RocketMQTemplate rocketMQTemplate;
    @Autowired
    public IBTelemetryPlanService telemetryPlanService;
    @Autowired
    public IRTelemetryPlanInstructionService planInstructionService;
    @Autowired
    public ISTelemetryPlanInstructionLogService instructionLogService;

    @Autowired
    public ISDingTalkLogService dingTalkLogService;
    @Autowired
    public IBPackageService packageService;

    @Autowired
    public IBTleService tleService;
    @Autowired
    public IBProviderServiceNotifyService providerServiceNotifyService;
    @Autowired
    public IBInstructionService instructionService;
    @Autowired
    public IBInstructionGroupService instructionGroupService;
    @Autowired
    private IBAnomalyAnalyzeTaskService anomalyAnalyzeTaskService;

    @Autowired
    private IBWatchRuleService watchRuleService;

    public String tempPath = "";

    private BProviderServiceNotify planStationHyAppNotify;
    private BProviderServiceNotify stationListHySyncNotify;

    /* 遥测参数异常检查线程池（单线程） */
    public ExecutorService newSingleThreadPool = Executors.newSingleThreadExecutor();


    @Autowired
    public SatTelemetryStatisticsFeignService satTelemetryStatisticsFeignService;

    @Autowired
    private IDCustomDictService customDictService;
    /*=======================遥测参数相关缓存==================================*/
    /**
     *
     */
    private final Map<Long, List<BPackage>> satellitePackageMap = new HashMap<>();
    /**
     * 遥测包和遥测参数的内存缓存
     */
    @Setter
    private Map<Long, List<BParam>> packageParamMap = new HashMap<>();
    /**
     * 遥测参数的内存缓存
     */
    private final Map<Long, BParam> paramMap = new HashMap<>();

    /**
     * 遥测包的内存缓存
     */
    private final Map<Long, BPackage> packageMap = new HashMap<>();


    /*=======================遥控指令相关缓存==================================*/
    /**
     * 卫星和指令分组的内存缓存
     */
    private final Map<Long, List<BInstructionGroup>> satelliteInstructionGroupMap = new HashMap<>();

    /**
     * 指令分组指令的内存缓存
     */
    @Setter
    private Map<Long, List<BInstruction>> groupInstructionMap = new HashMap<>();
    /**
     * 指令的内存缓存
     */
    private final Map<Long, BInstruction> instructionMap = new HashMap<>();

    /**
     * 指令分组的内存缓存
     */
    private final Map<Long, BInstructionGroup> instructionGroupMap = new HashMap<>();

    public void initSatelliteParamCache(Long initSatId) {
        ServiceUtil.instance.getPackageParamMap().clear();
        List<BParam> emptyParamList = new ArrayList<>();
        log.info("=========initSatelliteParamCache=====ST====");
        ServiceUtil.instance.setPackageParamMap(ServiceUtil.instance.getParamService().lambdaQuery()
                .select(BParam::getId, BParam::getPkgId, BParam::getParaCode, BParam::getParaName, BParam::getProcId, BParam::getProcDesc, BParam::getParamType, BParam::getSatelliteId)
                .eq(ObjectUtil.isNotNull(initSatId), BParam::getSatelliteId, initSatId)
                .list().stream().collect(Collectors.groupingBy(BParam::getPkgId)));
        ServiceUtil.instance.getPackageService().lambdaQuery().select(BPackage::getSatelliteId, BPackage::getId, BPackage::getPkgDesc, BPackage::getPkgCode)
                .eq(ObjectUtil.isNotNull(initSatId), BPackage::getSatelliteId, initSatId)
                .list().stream().collect(Collectors.groupingBy(BPackage::getSatelliteId)).forEach((satelliteId, packageList) -> {
                    Collections.sort(packageList, Comparator.comparing(BPackage::showCode));
                    ServiceUtil.instance.getSatellitePackageMap().put(satelliteId, packageList);
                    packageList.forEach(pkgInfo -> {
                        ServiceUtil.instance.getPackageMap().put(pkgInfo.getId(), pkgInfo);
                        List<BParam> paramList = ServiceUtil.instance.getPackageParamMap().getOrDefault(pkgInfo.getId(),emptyParamList );
                        Collections.sort(paramList, Comparator.comparing(BParam::showCode));
                        paramList.forEach(paramInfo -> {
                            ServiceUtil.instance.getParamMap().put(paramInfo.getId(), paramInfo);
                            CacheService.putParamCache(paramInfo);
                        });
                    });
                });
        log.info("=========initSatelliteParamCache=====END====");
    }

    @PostConstruct
    public void init() {
        instance = this;
        initTempPath();
        initSatelliteParamCache(null);
        initSatelliteInstructionCache();
    }

    private void initNotifyService() {
        planStationHyAppNotify = providerServiceNotifyService.lambdaQuery().eq(com.ht.cloud.model.entity.BProviderServiceNotify::getProviderId, 3L)
                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.PLAN_STATION_HY_APP.getFunCode()).one();
        if (ObjectUtil.isNull(planStationHyAppNotify)) {
           throw new InvalidParamException("【寰宇地面站计划资源申请】配置异常");
        }
        stationListHySyncNotify = providerServiceNotifyService.lambdaQuery().eq(com.ht.cloud.model.entity.BProviderServiceNotify::getProviderId, 3L)
                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.STATION_LIST_HY_SYNC.getFunCode()).one();
        if (ObjectUtil.isNull(stationListHySyncNotify)) {
           throw new InvalidParamException("【寰宇地面站列表同步】配置异常");
        }
    }

    private void initTempPath() {
        try {
            File tempFile = File.createTempFile("test", ".dat");
            tempPath = tempFile.getParent() + File.separator;
            tempFile.deleteOnExit();
        } catch (Exception e) {
        }
    }


    public void initSatelliteInstructionCache() {
        ServiceUtil.instance.getInstructionMap().clear();
        log.info("=========initSatelliteInstructionCache=====ST====");
        ServiceUtil.instance.setGroupInstructionMap(ServiceUtil.instance.getInstructionService().lambdaQuery().select(BInstruction::getId, BInstruction::getGroupId, BInstruction::getCode, BInstruction::getName)
                .list().stream().collect(Collectors.groupingBy(BInstruction::getGroupId)));
        ServiceUtil.instance.getInstructionGroupService().lambdaQuery().select(BInstructionGroup::getSatelliteId, BInstructionGroup::getId, BInstructionGroup::getCode, BInstructionGroup::getName)
                .list().stream().collect(Collectors.groupingBy(BInstructionGroup::getSatelliteId)).forEach((satelliteId, groupList) -> {
                    Collections.sort(groupList, Comparator.comparing(BInstructionGroup::showCode));
                    ServiceUtil.instance.getSatelliteInstructionGroupMap().put(satelliteId, groupList);
                    groupList.forEach(groupInfo -> {
                        ServiceUtil.instance.getInstructionGroupMap().put(groupInfo.getId(), groupInfo);
                        List<BInstruction> instructionList = ServiceUtil.instance.getGroupInstructionMap().get(groupInfo.getId());
                        if (CollectionUtil.isEmpty(instructionList)) {
                            log.error("无对应遥测指令集 {}", groupInfo.getId());
                            return;
                        }
                        Collections.sort(instructionList, Comparator.comparing(BInstruction::getCode));
                        instructionList.forEach(insInfo -> {
                            ServiceUtil.instance.getInstructionMap().put(insInfo.getId(), insInfo);
                        });
                    });
                });
        log.info("=========initSatelliteInstructionCache=====EBD====");
    }

}
