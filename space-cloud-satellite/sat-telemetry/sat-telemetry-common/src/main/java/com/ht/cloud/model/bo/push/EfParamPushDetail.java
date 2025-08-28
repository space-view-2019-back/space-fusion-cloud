package com.ht.cloud.model.bo.push;


import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.utils.NumberFormatUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EfParamPushDetail {

    private String c;
    private String r;
    private String v;
    private String d;

    public static EfParamPushDetail transEty(BParamData paramData) {
        return new EfParamPushDetail(
                paramData.getParaCode(),
                paramData.getRawValue(), NumberFormatUtil.formatToFourDecimalWithUnit(paramData.getParamValue(), ""),
                paramData.getParamValueDetail());
    }

}
