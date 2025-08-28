package com.ht.cloud.lifecycle;


import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.config.ForwardConfig;
import com.ht.cloud.config.ReceiveConfig;
import com.ht.cloud.tcp.NettyTcpServer;
import com.ht.cloud.tcp.client.NettyClient;
import com.ht.cloud.udp.UdpClient;
import com.ht.cloud.udp.UdpServer;
import com.ht.cloud.util.TcpDataUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private ForwardConfig forwardConfig;

    @Autowired
    private ReceiveConfig receiveConfig;

    @Override
    public void run(ApplicationArguments args) {
        TcpDataUtil.initFrameFmt();
        new NettyTcpServer(forwardConfig.getTcpConfig()).start();
        new UdpClient(forwardConfig.getUdpConfig()).start();
        if (ObjectUtil.isNotNull(receiveConfig)
                && ObjectUtil.isNotNull(receiveConfig.getTcpConfig())) {
            new NettyClient(receiveConfig).connect();
        }
        new UdpServer(forwardConfig.getUdpConfig().getPushPort()).start();
    }
}
