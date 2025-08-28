package com.ht.cloud.model.enums;

import com.ht.cloud.constant.SatGlobalConstant;
import lombok.AllArgsConstructor;
import lombok.Getter;


@Getter
@AllArgsConstructor
public enum SatServiceTypeEnum {

    DATA_TRANSMISSION(SatGlobalConstant.SAT_DATA_TRANSMISSION, "数传微服务"),
    INFORMATION(SatGlobalConstant.SAT_INFORMATION, "信息交互微服务"),
    SATELLITE(SatGlobalConstant.SAT_SATELLITE, "卫星资源微服务"),
    STATION(SatGlobalConstant.SAT_STATION, "地面站资源微服务"),
    TASK(SatGlobalConstant.SAT_TASK, "任务微服务"),
    TELEMETRY(SatGlobalConstant.SAT_TELEMETRY, "遥测微服务"),
    USER(SatGlobalConstant.SAT_USER, "用户微服务"),
    ;

    private String type;
    private String description;
}
