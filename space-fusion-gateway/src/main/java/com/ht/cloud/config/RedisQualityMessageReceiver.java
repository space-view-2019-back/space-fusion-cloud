package com.ht.cloud.config;

import com.ht.cloud.utils.CacheUtil;
import com.sf.core.model.bo.api.ServiceApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RedisQualityMessageReceiver {

    @Autowired
    private CacheUtil cacheUtil;

    public void receiveMessage(ServiceApi serviceApi, String channel) {
        assert serviceApi != null;
        log.info("刷新【{}】 权限,共{}个", serviceApi.getService(), serviceApi.getRequestApiList().size());
        cacheUtil.putServiceApi(serviceApi);
    }

}
