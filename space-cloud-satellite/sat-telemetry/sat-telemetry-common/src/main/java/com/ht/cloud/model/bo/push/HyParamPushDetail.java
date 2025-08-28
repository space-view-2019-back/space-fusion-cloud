package com.ht.cloud.model.bo.push;


import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.utils.NumberFormatUtil;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
public class HyParamPushDetail {

    private String paramCode;

    private String paramValue;

    public HyParamPushDetail(String paramCode, Double paramValue) {
        this.paramCode = paramCode;
        this.paramValue = NumberFormatUtil.formatToFourDecimalWithUnit(paramValue, "");
    }

    public HyParamPushDetail(String paramCode, String paramValue) {
        this.paramCode = paramCode;
        this.paramValue = paramValue;
    }

    public static HyParamPushDetail transEty(BParamData paramData) {
        return new HyParamPushDetail(paramData.getParaCode(), paramData.getParamValue());
    }
}
