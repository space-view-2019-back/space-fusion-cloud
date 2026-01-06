package com.ht.cloud.lifecycle;

import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatInfoGlobalConstant;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.netty.client.NettyClient;
import com.ht.cloud.netty.server.AsciiNettyServer;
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
    private IRedisService redisService;

    @Autowired
    private IBProviderTcpService providerTcpService;

    @Override
    public void run(ApplicationArguments args) {
        ServiceUtil.instance.initMemoryData();
        initTelemetryExitTime();
        initTcpConfig();

    }

    private void initTcpConfig() {

        List<BProviderTcp> tcpList =   providerTcpService.runNettyList();
        clearTcpLinkStatus(tcpList);

        List<BProviderTcp> clientTcpList = tcpList.stream().filter(BProviderTcp::nettyClient).toList();
        List<BProviderTcp> serverTcpList = tcpList.stream().filter(BProviderTcp::nettyServer).toList();
        List<BProviderTcp> asciiServerList = tcpList.stream().filter(BProviderTcp::asciiServer).toList();

        runNettyClientFactory(clientTcpList);
        runNettyServerFactory(serverTcpList);
        runNettyAsciiServerFactory(asciiServerList);

        List<BProviderTcp> socketTcpList = providerTcpService.lambdaQuery().eq(BProviderTcp::getType, ProviderTcpTypeEnum.WEBSOCKET).list();
        runWebSocketServerFactory(socketTcpList);
    }

    private void runNettyAsciiServerFactory(List<BProviderTcp> asciiServerList) {
        asciiServerList.forEach(serverInfo -> {
            new AsciiNettyServer(serverInfo).start();
        });
    }


    private void initTelemetryExitTime() {
        log.info("出境时间间隔为 {} ", SatInfoGlobalConstant.TELEMETRY_EXIT_SEC_TIME);
    }


    private void clearTcpLinkStatus(List<BProviderTcp> tcpList) {
        List<String> linkKeys = tcpList.stream().map(tcpInfo -> String.format(RedisGlobalConstant.HASH_SMC_INFORMATION_TCP_LINK_STATUS, tcpInfo.getId()))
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
