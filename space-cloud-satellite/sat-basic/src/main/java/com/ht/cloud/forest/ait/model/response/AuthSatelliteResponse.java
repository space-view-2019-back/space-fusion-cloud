package com.ht.cloud.forest.ait.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
public class AuthSatelliteResponse {

    private int total;
    private List<SatelliteStyle> rows;
    private int code;
    private String msg;

    @Data
    // 外层 Row
    public static class SatelliteStyle {
        private Long styleGuid;
        private String styleName;
        private String styleCode;

        private List<SatelliteBath> gBathCustomList;
        private List<Satelite> gSateliteList;

        @Data
        // 批次 Bath
        public static class SatelliteBath {
            private Long bathGuid;
            private Long styleGuid;
            private String bathName;
            private String bathCode;
            private List<Satelite> gSateliteList;
        }

        @Data
        // 卫星 Satelite
        public static class Satelite {
            private Long sateliteGuid;
            private String parentGuid;
            private String sateliteName;
            private String sateliteCode;
            //历史查询要用
            private Long sateliteSerialnum;
        }
    }
} 