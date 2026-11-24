package com.ht.cloud.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SatelliteErrorMonitorDTO {



    /**
     * 提示词
     */
    private String prompt;


    /**
     * 卫星列表
     */
    private String satelliteNames;

    private String reqHost;
    private String reqUser;
    private String reqPwd;

}
