package com.ht.cloud.config.properties;

import lombok.Data;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Data
@Accessors(chain = true)
public class SatelliteInfoProperties {

    /**
     * JDBC driver
     */
    private String driverClassName;
    /**
     * JDBC url 地址
     */
    private String url;
    /**
     * JDBC 用户名
     */
    private String username;
    /**
     * JDBC 密码
     */
    private String password;

    private String satName;

    private String satHeader;

    private String byteLen;

    private String bitRate;

    /**
     * 固定遥测区
     */
    private String regulaMark;

    private FrameConfigProperties frameCfg;

    private SatellitePackageProperties packageInfo;

}
