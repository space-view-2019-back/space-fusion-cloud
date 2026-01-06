package com.ht.cloud.controller;

import com.github.benmanes.caffeine.cache.Cache;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.cache.wrapper.BytesWrapper;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.telemetry.ParamProcessCache;
import com.sf.core.annotation.SatPermission;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.AbstractMap;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

/**
 * 测试接口
 */
@Slf4j
@RestController
@RequestMapping("/test")
@SatPermission(apiDesc = "测试接口", satellite = true)
public class TestController {

    /**
     * 查看参数ID处理缓存映射
     */
    @SatPermission(apiDesc = "查看参数ID处理缓存映射", satellite = true)
    @PostMapping(value = "/watchParamIdProcessCacheMap")
    public LinkedHashMap<String, Integer> watchParamIdProcessCacheMap() {
        ConcurrentMap<Long, Cache<BytesWrapper, ParamProcessCache>> paramIdProcessCacheConcurrentMap = CacheManager.getParamIdProcessCacheMap().asMap();

        LinkedHashMap<String, Integer> paramSizeSortedMap = paramIdProcessCacheConcurrentMap.entrySet()
                .stream()
                .map(entry -> {
                    Long paramId = entry.getKey();
                    BParam param = CacheManager.getBParam(paramId);
                    int paramCacheSize = entry.getValue().asMap().size();
                    return new AbstractMap.SimpleEntry<>(String.format("【%s】%s_%s_[%s字节]", CacheManager.getBSatelliteCnName(param.getSatelliteId()), param.getParaCode(), param.getParaName(), param.getParaLen()), paramCacheSize);
                })
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder())) // 根据缓存大小逆序排序
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new // 使用LinkedHashMap来保持排序后的顺序
                ));


        return paramSizeSortedMap;
    }
}
