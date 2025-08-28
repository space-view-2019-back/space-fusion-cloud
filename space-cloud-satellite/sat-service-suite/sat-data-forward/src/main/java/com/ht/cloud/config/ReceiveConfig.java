package com.ht.cloud.config;

import com.ht.cloud.model.vo.ReceiveTcpConfig;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "receive-config")
@Data
public class ReceiveConfig {

    private List<ReceiveTcpConfig> udpConfig;

    private ReceiveTcpConfig tcpConfig;

}
