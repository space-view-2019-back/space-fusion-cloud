package com.ht.cloud.utils;


import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.model.bo.api.RequestApi;
import com.sf.core.model.bo.api.ServiceApi;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class CacheUtil implements CommandLineRunner {

    private final Map<String, Map<String, RequestApi>> serviceApiCacheMap = new HashMap<>();

    @Autowired
    @Getter
    private IRedisService redisService;

    private static final RequestApi SOCKET_API = new RequestApi(ApiTypeEnum.SOCKET_API);

    public RequestApi getCacheApi(String api) {
        if (api.contains("infoWebSocket")) {
            // 前面已经处理过，不需要再处理
            return SOCKET_API;
        }
        String service = api.split("/")[1];
        try {
            return serviceApiCacheMap.get(service).get(api);
        } catch (Exception e) {
            // 异常API
            return null;
        }

    }

    public void putServiceApi(ServiceApi serviceApi) {
        putServiceApi(serviceApi.getService(), serviceApi.getRequestApiList());
        redisService.hSet(SfCoreRedisGlobalConstant.HASH_SMC_GATEWAY_PERMISSION_API, serviceApi.getService(), JacksonUtil.toJsonString(serviceApi.getRequestApiList()));
    }

    private void putServiceApi(String service, List<RequestApi> requestApiList) {
        Map<String, RequestApi> apiMap = new HashMap<>();
        requestApiList.forEach(requestInfo -> {
            apiMap.put(String.format("/%s%s", service, requestInfo.getApiPath()), requestInfo);
        });
        serviceApiCacheMap.put(service, apiMap);
    }

    @Override
    public void run(String... args) {
        redisService.hGetAll(SfCoreRedisGlobalConstant.HASH_SMC_GATEWAY_PERMISSION_API).forEach((rKey, rVal) -> {
            log.info("缓存加载【{}】 权限", rKey);
            putServiceApi(rKey.toString(), JacksonUtil.jsonToList(rVal.toString(), RequestApi.class));
        });
    }
}
