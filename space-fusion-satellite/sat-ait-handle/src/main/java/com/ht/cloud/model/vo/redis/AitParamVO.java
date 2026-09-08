package com.ht.cloud.model.vo.redis;

import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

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

    public static void main(String[] args) {
        AitParamVO aitParamVO = new AitParamVO();
        aitParamVO.setStarCode("SAT001");
        aitParamVO.setParamCode("XS001");
        aitParamVO.setRawValue("1");
        aitParamVO.setGatherTime("2020-01-01 00:00:00");
        System.out.println(JacksonUtil.toJsonString(List.of(aitParamVO)));
    }
}
