package com.ht.cloud.model.dto.redis;

import lombok.Data;

@Data
public class TelemetryPackageData {

    private Long starCode;

    private String tmPkgId;

    private String tmPkgCode;

    private String tmPkgFlag;

    /**
     *  需要了再使用
     */
    private String tmPkgHeadData;

    private String tmPkgData;
    private String testLevel;
    private String devResourceCode;
    private String devChannelCode;
    private String dataSource;
    private Integer starTime;
    private String gatherTime;
    private Integer dataTag;
    private Integer dataSaveTag;
    private Long frameGuid;
    private String protocol;

}
