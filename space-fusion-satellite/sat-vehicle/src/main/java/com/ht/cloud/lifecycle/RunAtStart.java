package com.ht.cloud.lifecycle;

import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.netty.server.AsciiNettyServer;
import com.ht.cloud.netty.server.GpsNettyServer;
import com.ht.cloud.service.IBProviderTcpService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IBProviderTcpService providerTcpService;


    @Override
    public void run(ApplicationArguments args) {
                this.runNettyServerFactory();
    }

    private void runNettyServerFactory() {
        runNettyAsciiServerFactory(providerTcpService.queryProviderTcp(ProviderTcpTypeEnum.VEHICLE_SENSOR, true));
        runNettyGPSServerFactory(providerTcpService.queryProviderTcp(ProviderTcpTypeEnum.VEHICLE_GPS, true));
    }

    private void runNettyAsciiServerFactory(List<BProviderTcp> asciiServerList) {
        asciiServerList.forEach(serverInfo -> {
            new AsciiNettyServer(serverInfo).start();
        });
    }

    private void runNettyGPSServerFactory(List<BProviderTcp> asciiServerList) {
        asciiServerList.forEach(serverInfo -> {
            new GpsNettyServer(serverInfo).start();
        });
    }

}
