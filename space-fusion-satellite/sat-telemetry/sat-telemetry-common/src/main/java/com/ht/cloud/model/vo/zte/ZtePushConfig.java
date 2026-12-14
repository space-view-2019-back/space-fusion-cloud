package com.ht.cloud.model.vo.zte;


import com.ht.cloud.model.enums.TelemetryTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ZtePushConfig {

    private Long satId;
    private String packageCode;
    private Map<String,String> paramMap;
    private String zteSatId;
    private List<TelemetryTypeEnum> paramType;
    private Long tleMaxHour ;
    private Long paramMaxHour ;
}
