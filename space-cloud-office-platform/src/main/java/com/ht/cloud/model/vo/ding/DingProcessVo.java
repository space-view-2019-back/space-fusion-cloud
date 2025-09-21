package com.ht.cloud.model.vo.ding;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
public class DingProcessVo {

    private String outTrackId;

    private DingProcessCardOptionsVo cardOptions;

    private DingProcessPrivateDataVo userPrivateData;


    public DingProcessVo(String outTrackId) {
        this.outTrackId = outTrackId;
        this.cardOptions = new DingProcessCardOptionsVo();
    }

    public static DingProcessVo makeVo(String outTrackId, Map<String, String> cardParamMap) {
        DingProcessVo dingProcessVo = new DingProcessVo(outTrackId);
        dingProcessVo.setUserPrivateData(new DingProcessPrivateDataVo(cardParamMap));
        return dingProcessVo;
    }
}
