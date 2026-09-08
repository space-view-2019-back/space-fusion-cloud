package com.ht.cloud.controller;

import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.ParseDatConfig;
import com.ht.cloud.startup.ParamDataPusher;
import com.ht.cloud.thread.DataTransPackageThread;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 遥测参数数据接口
 */
@Slf4j
@RestController
@RequestMapping("/paramData")
@SatPermission(apiDesc = "遥测参数数据接口", satellite = true)
public class ParamDataController {
    /**
     * 解析数传遥测包
     *
     * @param parseDatConfig
     * @return
     */
    @SatPermission(apiDesc = "解析数传遥测包", satellite = true)
    @PostMapping("/parseDatPackage")
    public CommonResponse<String> parseDatPackage(@RequestBody  @Valid ParseDatConfig parseDatConfig) {
        parseDatConfig.setSatelliteId(CacheManager.getObsPathSatInfo(parseDatConfig.getObsFilePath()));
        ParamDataPusher.singleThreadPool.execute(new DataTransPackageThread(parseDatConfig));
        return CommonResponse.success();
    }


    /**
     * 解析协议类型自定义包
     * TODO:此方法改造后待测试
     *
     * @param satelliteId 卫星id
     * @param packageName 自定义包名称
     * @param packageData 自定义包数据（hex）
     * @param planId      圈次id
     */
    @SatPermission(apiDesc = "解析协议类型自定义包", satellite = true)
    @PostMapping("/handleCustomizedPackage")
    public void handleCustomizedPackage(Long satelliteId, String packageName, String packageData, Long planId) {
        // BSatellite satellite = this.satelliteService.getById(satelliteId);
        //
        // /* 查询自定义包 */
        // BCustomizedPackage customizedPackage = this.customizedPackageService.lambdaQuery()
        //         .eq(BCustomizedPackage::getSatelliteId, satelliteId)
        //         .eq(BCustomizedPackage::getPkgDesc, packageName)
        //         .one();
        //
        // /* 校验自定义包timeConfig字段 */
        // if (ObjectUtil.isNull(customizedPackage.getTimeConfigObj())) {
        //    throw new InvalidParamException("自定义包timeConfig字段为空或格式错误！");
        // }
        //
        // /* 根据自定义包查询包内自定义参 */
        // List<BCustomizedParam> customizedParams = this.customizedParamService.lambdaQuery()
        //         .eq(BCustomizedParam::getCustomizedPackageId, customizedPackage.getId())
        //         .eq(BCustomizedParam::getHandleType, CustomizedParamHandleTypeEnum.PROTOCOL)
        //         .orderByAsc(BCustomizedParam::getParaCode)
        //         .list();
        //
        // /* 解析自定义包 */
        // LocalDateTime now = LocalDateTime.now();
        // List<BParamData> paramDatas = new ArrayList<>();
        // customizedParams.forEach(customizedParam -> {
        //     BCustomizedPackage.TimeConfig timeConfigObj = customizedPackage.getTimeConfigObj();
        //     try {
        //         String packageDataBin = HexUtil.hex2Bin(packageData);
        //         String second = ProtocolParam.extractMaskedRawValueBin(packageDataBin, timeConfigObj.getSecondBitEnd(), timeConfigObj.getSecondBitStart(), timeConfigObj.getSecondHexLen());
        //         String millisecond = ProtocolParam.extractMaskedRawValueBin(packageDataBin, timeConfigObj.getMillisecondBitEnd(), timeConfigObj.getMillisecondBitStart(), timeConfigObj.getMillisecondHexLen());
        //         /* 获取当前星时 */
        //         LocalDateTime satelliteTime = timeConfigObj.getBaseTime()
        //                 .plusSeconds(Long.parseLong(second, 16))
        //                 .plusNanos(HexUtil.toLongDec(millisecond, RadixEnum.HEX) * 1000000);
        //
        //         /* 解析协议类型自定义参数 */
        //         ProtocolParam protocolParam = ProtocolParam.make(satellite, customizedParam);
        //         String unmaskedRawValueHex = ProtocolParam.extractUnmaskedRawValue(protocolParam.getParam(), packageData);
        //         BParamData paramData = protocolParam.unpack(planId, DelayFlagEnum.REALTIME, unmaskedRawValueHex, satelliteTime, now);
        //         paramDatas.add(paramData);
        //
        //         /* 缓存数据 */
        //         CacheService.cacheParamData(customizedParam.getId(), DelayFlagEnum.REALTIME, paramData);
        //     } catch (Exception e) {
        //         e.printStackTrace();
        //     }
        // });
        //
        // BParamData firstParamData = paramDatas.get(0);
        // BPackageData pkgData = new BPackageData(
        //         packageData, firstParamData.getDelayFlag(), Boolean.TRUE,
        //         firstParamData.getSatelliteTime(), firstParamData.getInsertTime(),
        //         firstParamData.getSatelliteId(), customizedPackage.getId(), planId);
        // pkgData.setBPackage(BPackage.convertBCustomizedPackage(customizedPackage));
        // pkgData.setParamDataList(paramDatas);
        //
        // /* 发送数据到MQ */
        // HealthCheckMessageBO healthCheckMessage = new HealthCheckMessageBO();
        // healthCheckMessage.setSatelliteId(satelliteId);
        // healthCheckMessage.setPackageDataList(Collections.singletonList(pkgData));
        // healthCheckMessage.setSatelliteTime(firstParamData.getSatelliteTime());
        // healthCheckMessage.setFrameInsertTime(now);
        // HealthCheckConsumer.consume(healthCheckMessage);
    }
}