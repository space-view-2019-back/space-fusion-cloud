package com.ht.cloud.model.vo.zte;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZteGnssDataVo {


    private String sateId;

    private List<GnssData> gnss;

    public ZteGnssDataVo(String sateId) {
        this.sateId = sateId;
        gnss = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GnssData {

        private String paramCode;

        private String value;

        public static   GnssData makeEty( String paramCode, String value) {
            return new GnssData(paramCode,value);
        }
    }

    public void addData(String paramCode, String value) {
        this.gnss.add(GnssData.makeEty(paramCode,value));
    }

}
