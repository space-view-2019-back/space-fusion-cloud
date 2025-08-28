package com.ht.cloud.model.bo.push;


import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.Sm4Util;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EfParamPush {

    private String satelliteIdentify;

    private String satelliteTime;

    private List<EfParamPushDetail> paramList;

    public EfParamPush(String satelliteIdentify, String satelliteTime) {
        this.satelliteIdentify = satelliteIdentify;
        this.satelliteTime = satelliteTime;
        this.paramList = new ArrayList<>();
    }

    public Map<String, String> aesData() {
        Map<String, String> paramMap = new HashMap<>();
        String jsonData = JacksonUtil.toJsonString(this);
        log.info("push ==>> {}", jsonData);
        paramMap.put("data", Sm4Util.encrypt(jsonData));
        return paramMap;
    }
}
