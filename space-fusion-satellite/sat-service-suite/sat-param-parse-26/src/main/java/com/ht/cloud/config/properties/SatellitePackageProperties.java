package com.ht.cloud.config.properties;

import lombok.Data;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Data
@Accessors(chain = true)
public class SatellitePackageProperties {

    private String version;
    private String type;
    private String subHeader;
    private String appMark;
    private String groupMark;
    private String packageCount;
    private String packageLength;

}
