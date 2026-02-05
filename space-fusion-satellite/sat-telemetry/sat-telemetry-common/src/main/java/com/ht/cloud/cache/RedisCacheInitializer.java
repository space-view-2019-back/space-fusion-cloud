package com.ht.cloud.cache;

import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.service.IBParamService;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @program: sat_manager
 * @description:
 * @author: JiachengLai
 * @create: 2020-07-03
 **/

@Slf4j
@Order(3)
@Component
public class RedisCacheInitializer implements CommandLineRunner {
    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBParamService paramService;

    @Override
    public void run(String... args) {
        /* 缓存热点数据到Redis */
        initParamIdParamJsonMap();
        this.cacheSatellitePkgParamsMap();
        this.cacheParaCodeBParamMap();
    }

    /**
     * 缓存key-pkgCode value-bParams的Map
     */
    private void cacheSatellitePkgParamsMap() {
        List<BParam> allParams = paramService.list();
        Map<Long, List<BParam>> satelliteIdBParamsMap = allParams.stream().collect(Collectors.groupingBy(BParam::getSatelliteId));
        satelliteIdBParamsMap.forEach((satelliteId, bParams) -> {
            Map<String, String> pkgCodeBParamJsonsMap = new HashMap<>();
            bParams.stream()
                    .collect(Collectors.groupingBy(e -> e.getParaCode().substring(0, 2)))
                    .forEach((pkgCode, pkgParams) -> pkgCodeBParamJsonsMap.put(pkgCode, JacksonUtil.toJsonString(pkgParams)));
            redisService.hSetAll(String.format(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_BPARAM_SATELLITEID_PKGCODE_BPARAMS, satelliteId), pkgCodeBParamJsonsMap);
        });
    }

    /**
     * 缓存key-paraCode value-bParam的Map
     */
    private void cacheParaCodeBParamMap() {
        /* 查询所有的遥测参数 */
        List<BParam> params = paramService.list();
        /* 查询用户自定义参数并将其转换为BParam */
        Map<Long, List<BParam>> satelliteIdBParamsMap = params.stream().collect(Collectors.groupingBy(BParam::getSatelliteId));
        satelliteIdBParamsMap.forEach((satelliteId, bParams) -> {
            Map<String, String> paraCodeBParamMap = new HashMap<>();
            bParams.forEach(param -> paraCodeBParamMap.put(param.getParaCode(), JacksonUtil.toJsonString(param)));
            redisService.hSetAll(String.format(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_BPARAM_SATELLITEID_PARACODE_BPARAM, satelliteId), paraCodeBParamMap);
        });
    }

    /**
     * 缓存所有参数信息和自定义参数信息
     * ,key-paramId value-paramJson
     */
    public static void initParamIdParamJsonMap() {
        Map<String, String> paramIdParamJsonMap = SpringUtil
                .getBean(IBParamService.class)
                .list()
                .stream()
                .collect(Collectors.toMap(e -> e.getId().toString(), JacksonUtil::toJsonString));
        SpringUtil.getBean(IRedisService.class).del(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAM_PARAMID);
        SpringUtil.getBean(IRedisService.class).hSetAll(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAM_PARAMID, paramIdParamJsonMap);
    }
}
