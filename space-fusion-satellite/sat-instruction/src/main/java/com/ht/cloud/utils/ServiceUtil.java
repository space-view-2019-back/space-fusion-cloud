package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.controller.InstructionApplicationController;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.hy.HuanYuApiEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.InformationFeignService;
import com.ht.cloud.service.feign.SatTelemetryConsumerFeignService;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.StrUtil;
import com.sf.mq.service.IRocketMQService;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author WangHuan
 * @date 2021年4月28日
 */
@Slf4j
@Getter
@Component
public class ServiceUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private IRTelemetryPlanInstructionService telemetryPlanInstructionService;

    @Autowired
    private IBInstructionRuleService instructionRuleService;

    @Autowired
    private IBProviderServiceNotifyService providerServiceNotifyService;

    @Autowired
    private InstructionValidateService instructionValidateService;

    @Autowired
    private ISTelemetryPlanInstructionLogService instructionLogService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBParamService paramService;

    @Autowired
    private InformationFeignService informationFeignService;

    @Autowired
    private SatBasicFeignService satBasicFeignService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBInstructionService instructionService;

    @Autowired
    private ISTelemetryPlanLogService telemetryPlanLogService;

    @Autowired
    private IRTemplateBlockCategoryService templateBlockCategoryService;

    @Autowired
    private IBInstructionBlockCategoryDetailService instructionBlockCategoryDetailService;

    @Autowired
    private IBBlockCategoryService blockCategoryService;

    @Autowired
    private IRDataBlockInstructionCategoryTypeService dataBlockInstructionCategoryTypeService;

    @Autowired
    private IBDataBlockTypeService dataBlockTypeService;

    @Autowired
    private IBDataBlockTypeDetailService dataBlockTypeDetailService;

    @Autowired
    private SatTelemetryConsumerFeignService satTelemetryConsumerFeignService;

    private BProviderServiceNotify insAppNotify;

    private BProviderServiceNotify insUploadNotify;

    private BProviderServiceNotify insHighSpeedUploadNotify;

    @Autowired
    private IBParamService paramsService;

    @Autowired

    private InstructionApplicationController instructionApplicationController;

    @Autowired

    private IBInstructionApplicationService instructionApplicationService;


    @Setter
    private Map<Long, String> instructionMap = new HashMap<>();


    private byte[] rsByte = new byte[128];

    /**
     * 参数MAP
     */
    private Map<Long, BParam> paramCacheMap = null;

    @PostConstruct
    private void init() {
        instance = this;
        initParamCacheMap();
//        initEfNotifyApi();
        init128Byte();
        initInstructionMap();
    }

    private void initParamCacheMap() {
        paramCacheMap =  paramsService.lambdaQuery().select(BParam::getId,BParam::getParaCode,BParam::getParaName,BParam::getProcDesc).list()
                .stream().collect(Collectors.toMap(BParam::getId, Function.identity()));


    }

    private void init128Byte() {
        byte defByte = (byte) -86;
        Arrays.fill(rsByte, defByte);
    }

    private void initInstructionMap() {
        Map<Long, String> idBInstructionMap = instructionService.lambdaQuery().eq(BInstruction::getStatus, ApplyStatus.APPLY_SUCCESS)
                .select(BInstruction::getId, BInstruction::getCode)
                .eq(BInstruction::getIsDisable, false).list().stream().collect(Collectors.toMap(BInstruction::getId, BInstruction::getCode));
        ServiceUtil.instance.setInstructionMap(idBInstructionMap);
    }


    private void initEfNotifyApi() {
        insAppNotify = providerServiceNotifyService.lambdaQuery().eq(com.ht.cloud.model.entity.BProviderServiceNotify::getProviderId, 99L)
                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.INS_APPLICATION.getFunCode()).one();
        if (ObjectUtil.isNull(insAppNotify)) {
           throw new InvalidParamException("【上注指令申请结果推送】配置异常");
        }
        insUploadNotify = providerServiceNotifyService.lambdaQuery().eq(com.ht.cloud.model.entity.BProviderServiceNotify::getProviderId, 99L)
                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.INS_UPLOAD_RET.getFunCode()).one();
        if (ObjectUtil.isNull(insUploadNotify)) {
           throw new InvalidParamException("【上注指令发送结果推送】配置异常");
        }
        insHighSpeedUploadNotify = providerServiceNotifyService.lambdaQuery().eq(com.ht.cloud.model.entity.BProviderServiceNotify::getProviderId, 99L)
                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.INS_SPEED_UPLOAD_UPLOAD_RET.getFunCode()).one();
        if (ObjectUtil.isNull(insHighSpeedUploadNotify)) {
           throw new InvalidParamException("【高速遥控上注结果推送】配置异常");
        }
    }

    public BParam getParamCache(Long paramId) {
        return paramCacheMap.get(paramId);
    }

    /**
     * 获取卫星星时
     */
    public static LocalDateTime getSatelliteTime(Long satelliteId, Long taskId, Boolean delay) {
        try {
            CommonResponse<String> satelliteTimeResp = ServiceUtil.instance.satTelemetryConsumerFeignService.getSatelliteTime(satelliteId, taskId, delay);
            if (!satelliteTimeResp.isStatus()
                    || StrUtil.isEmpty(satelliteTimeResp.getInfo())) {
                return null;
            }
            String formattedSatelliteTime = satelliteTimeResp.getInfo();
            return DateUtil.toLocalDateTime(formattedSatelliteTime, "yyyy-MM-dd HH:mm:ss.SSS");

        } catch (Exception e) {
        }
        return null;
    }

}
