package com.wfms.properties;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Slf4j
@Getter
@Setter
@ConfigurationProperties(prefix = "qx")
public class QxProperties {

    private String dingRedirectUrl;

    private String workInputUrl;

    private String allowOrigin;

}
