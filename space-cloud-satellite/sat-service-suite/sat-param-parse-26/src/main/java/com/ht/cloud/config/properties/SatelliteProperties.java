package com.ht.cloud.config.properties;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Getter
@Setter
@ConfigurationProperties(prefix = "satellite")
public class SatelliteProperties {

    private String outPath;

    private Map<String, SatelliteInfoProperties> satelliteInfos = new LinkedHashMap<>();

    public Map<String, SatelliteInfoProperties> getSatelliteInfos() {
        return satelliteInfos;
    }

    public void setSatelliteInfos(Map<String, SatelliteInfoProperties> satelliteInfos) {
        this.satelliteInfos = satelliteInfos;
    }
}
