package com.ht.cloud.lifecycle;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatInfoGlobalConstant;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.netty.client.NettyClient;
import com.ht.cloud.netty.server.NettyServer;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.websocket.WebSocketServer;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IDEnumerateService enumerateService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBProviderTcpService providerTcpService;

    @Autowired
    private IBProviderService providerService;

    @Autowired
    private IBSecretkeyService secretkeyService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;


    @Autowired
    private IBStationService stationService;


    @Override
    public void run(ApplicationArguments args) {
        ServiceUtil.instance.initMemoryData();
        initTelemetryExitTime();
        initTcpConfig();
//        handleTransData();
    }

    private void initTcpConfig() {

        List<BProviderTcp> tcpList =   providerTcpService.runNettyList();
        clearTcpLinkStatus(tcpList);

        List<BProviderTcp> clientTcpList = tcpList.stream().filter(BProviderTcp::nettyClient).toList();
        List<BProviderTcp> serverTcpList = tcpList.stream().filter(BProviderTcp::nettyServer).toList();

        runNettyClientFactory(clientTcpList);
        runNettyServerFactory(serverTcpList);

        List<BProviderTcp> socketTcpList = providerTcpService.lambdaQuery().eq(BProviderTcp::getType, ProviderTcpTypeEnum.WEBSOCKET).list();
        runWebSocketServerFactory(socketTcpList);
    }


    private void initTelemetryExitTime() {
        DEnumerate exitTimeConfig = enumerateService.getOneByLabel("TELEMETRY_EXIT_TIME");
        if (ObjectUtil.isNotNull(exitTimeConfig)) {
            SatInfoGlobalConstant.TELEMETRY_EXIT_TIME = Integer.valueOf(exitTimeConfig.getValue());
        }
        log.info("出境时间间隔为 {} ", SatInfoGlobalConstant.TELEMETRY_EXIT_TIME);
    }


    private void clearTcpLinkStatus(List<BProviderTcp> tcpList) {
        List<String> linkKeys = tcpList.stream().map(tcpInfo -> String.format(RedisGlobalConstant.HASH_SMC_INFORMATION_TCP_LINK_STATUS, tcpInfo.getTcpDesc()))
                .toList();
        redisService.del(linkKeys);
        log.info("清除所有连接状态信息！");
    }

    private void runNettyClientFactory(List<BProviderTcp> tcpList) {
        tcpList.forEach(clientInfo -> {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                new NettyClient(clientInfo).connect();
            });
        });
    }


    private void runNettyServerFactory(List<BProviderTcp> serverTcpList) {
        serverTcpList.forEach(serverInfo -> {
            new NettyServer(serverInfo).start();
        });
    }

    private void runWebSocketServerFactory(List<BProviderTcp> serverTcpList) {
        serverTcpList.forEach(serverInfo -> {
            new WebSocketServer(serverInfo).start();
        });
    }

}
