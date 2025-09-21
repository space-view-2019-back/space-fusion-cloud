package com.ht.cloud.model.vo;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WeatherInfo {

    // 天气情况
    private String wea;

    // 实况温度
    private String tem;

}
