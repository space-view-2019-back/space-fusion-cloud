package com.ht.cloud.config;

import com.ht.cloud.model.bo.CxwTcpConfig;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "forward-config")
@Data
public class ForwardConfig {

    private CxwTcpConfig tcpConfig;

}
