package com.ht.cloud.lifecycle;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import com.baomidou.dynamic.datasource.creator.DefaultDataSourceCreator;
import com.ht.cloud.cache.AitDynamicDataSourceCache;
import com.ht.cloud.config.RedisTelemetryTopicRegistrar;
import com.ht.cloud.dao.mapper.BPkgMapper;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.service.IBParaClassService;
import com.ht.cloud.service.IGBathService;
import com.ht.cloud.service.IGSateliteService;
import com.ht.cloud.service.IGStyleService;
import com.ht.cloud.util.ServiceUtil;
import com.ht.cloud.websocket.WebSocketServer;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IGStyleService styleService;

    @Autowired
    private DefaultDataSourceCreator dataSourceCreator;

    @Autowired
    private DynamicRoutingDataSource dynamicRoutingDataSource;

    @Autowired
    private IBParaClassService paraClassService;

    @Autowired
    private IGSateliteService sateliteService;

    @Autowired
    private IGBathService bathService;

    @Autowired
    private RedisTelemetryTopicRegistrar redisTelemetryTopicRegistrar;

    @Value("${server.port}")
    private int port;

    @Override
    public void run(ApplicationArguments args) {
        loadStyleDb();
    }

    private void loadStyleDb() {

        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            BProviderTcp serverInfo = new BProviderTcp();
            serverInfo.setPort(port + 100);
            serverInfo.setId(ServiceUtil.SERVICE_ID);
            new WebSocketServer(serverInfo).start();
        });

        AitDynamicDataSourceCache aitDynamicDataSourceCache = new AitDynamicDataSourceCache(dataSourceCreator, dynamicRoutingDataSource);
        ServiceUtil.instance.aitDynamicDataSourceCache(aitDynamicDataSourceCache);

        List<GStyle> styleList = styleService.list();
        if (CollectionUtil.isEmpty(styleList)) {
            log.warn("G_STYLE 表暂无可用数据源配置，跳过动态数据源初始化");
            return;
        }
        List<GSatelite> sateliteList = sateliteService.lambdaQuery()
                .isNotNull(GSatelite::getSateliteSerialnum)
//                .in(GSatelite::getSateliteSerialnum,StrUtil.split("1245697,1245699",",").stream().map(Long::valueOf).collect(Collectors.toList()))
                .list();

        redisTelemetryTopicRegistrar.subscribeTelemetryChannel( sateliteList.stream().map(GSatelite::getSateliteSerialnum).toList());

        sateliteList.forEach(item -> {

            ServiceUtil.instance.getSatCodeMap().put(item.getSateliteGuid(), item.getSateliteSerialnum());
            ServiceUtil.instance.getSatCodeMap().put(item.getSateliteSerialnum(), item.getSateliteGuid());
        });

        Map<Long, List<GSatelite>> satelliteMap = sateliteList.stream().collect(Collectors.groupingBy(GSatelite::getParentGuid));
        Map<Long, List<Long>> satelliteNumMap = new HashMap<>();
        Map<Long, List<GBath>> batchMap = bathService.list().stream().collect(Collectors.groupingBy(GBath::getStyleGuid));

        styleList.forEach(style -> {
            List<Long> sateNumList = satelliteNumMap.getOrDefault(style.getStyleGuid(), new ArrayList<>());
            satelliteMap.getOrDefault(style.getStyleGuid(), new ArrayList<>()).forEach(item -> {
                sateNumList.add(item.getSateliteSerialnum());
            });
            batchMap.getOrDefault(style.getStyleGuid(), new ArrayList<>()).forEach(batch -> {
                satelliteMap.getOrDefault(batch.getBathGuid(), new ArrayList<>()).forEach(item -> {
                    sateNumList.add(item.getSateliteSerialnum());
                });
            });
            satelliteNumMap.put(style.getStyleGuid(), sateNumList);
        });


        styleList
//                .stream().filter(item -> "KT_4_B".equals(item.getStyleDbName()))
                .forEach(style -> {
                    try {
                        String dsKey = aitDynamicDataSourceCache.register(style);
                        List<Long> satelliteNumList =    satelliteNumMap.get(style.getStyleGuid());
                        paraClassService.initParamClass(aitDynamicDataSourceCache, dsKey,satelliteNumList);
//                log.info("数据源 [{}] 初始化完成", dsKey);
                    } catch (Exception ex) {
                        log.error("初始化样式 [{}] 对应的数据源失败", style.getStyleCode(), ex);
                    }
                });

    }
}
