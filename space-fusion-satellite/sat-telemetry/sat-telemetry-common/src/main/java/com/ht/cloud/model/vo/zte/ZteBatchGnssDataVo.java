package com.ht.cloud.model.vo.zte;


import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;


@Data
@AllArgsConstructor
public class ZteBatchGnssDataVo {

    private EmptyData code;

    private List<BoData> bo;

    @JsonIgnore
    private BoData curBo;

    public ZteBatchGnssDataVo() {
        this.code = new EmptyData();
        this.bo = new ArrayList<>();
    }

    @Data
    public static class EmptyData {
        private String message = "Success";
        private String code = "0000";

        public static EmptyData error(String message) {
            EmptyData emptyData = new EmptyData();
            emptyData.setCode("9999");
            emptyData.setMessage(message);
            return emptyData;
        }
    }

    @Data
    public static class BoData {
        private List<GnssData> gnss;
        private String satId;

        public BoData(String satId) {
            this.satId = satId;
            gnss = new ArrayList<>();
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GnssData {
        private String paramCode;
        private String value;

        public static GnssData makeEty(String paramCode, String value) {
            return new GnssData(paramCode, value);
        }
    }

    public static ZteBatchGnssDataVo error(String message) {
        ZteBatchGnssDataVo zteBatchGnssDataVo = new ZteBatchGnssDataVo();
        zteBatchGnssDataVo.setCode(EmptyData.error(message));
        return zteBatchGnssDataVo;

    }

    public void addData(String paramCode, String value) {
        this.curBo.getGnss().add(GnssData.makeEty(paramCode, value));
    }

    public void addLine(String satId) {
        this.curBo = new BoData(satId);
        this.bo.add(curBo);
    }

}
