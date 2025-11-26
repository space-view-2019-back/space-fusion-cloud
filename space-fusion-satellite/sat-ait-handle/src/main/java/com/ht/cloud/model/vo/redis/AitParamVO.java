package com.ht.cloud.model.vo.redis;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AitParamVO {

    private String starCode;
    private String paramCode;
    private String rawValue;
    private String valueDesc;
    private String gatherTime;

    private String pkgKey() {
        return paramCode.substring(0, 2);
    }

    public String packageId() {
        return String.format("%s_%s", starCode, pkgKey());
    }
    public String paramId() {
        return String.format("%s_%s", packageId() , paramCode);
    }
}
