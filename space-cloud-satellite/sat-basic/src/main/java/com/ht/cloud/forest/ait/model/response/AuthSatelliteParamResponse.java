package com.ht.cloud.forest.ait.model.response;

import cn.hutool.core.util.IdUtil;
import com.ht.cloud.forest.ait.model.request.TelemetryParamQueryRequest;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BParam;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
public class AuthSatelliteParamResponse {

    private int total;
    private List<ParamData> rows;
    private int code;
    private String msg;

    @Data
    // 一级节点
    public static class ParamData {
        private Long paraGuid;
        private String paraCode;
        private String paraName;

        public BParam transEty(String satelliteId,Long pkgId) {
            BParam bParam = new BParam();
            bParam.setId(IdUtil.getSnowflakeNextId());
            bParam.setPkgId(pkgId);
            bParam.setParaCode(paraCode);
            bParam.setParaName(paraName);
            bParam.setProcDesc(String.valueOf(paraGuid));
            bParam.setAitFlag(Boolean.TRUE);
            bParam.setSatelliteId(Long.valueOf(satelliteId));
            return bParam;
        }
    }
    public static TelemetryParamQueryRequest.ParamInfo queryEty(Long satelliteId,String paraCode) {
        TelemetryParamQueryRequest.ParamInfo paramInfo = new TelemetryParamQueryRequest.ParamInfo();
        paramInfo.setParamCode(paraCode);
        paramInfo.setSatelliteID(satelliteId);
        return paramInfo;
    }
} 